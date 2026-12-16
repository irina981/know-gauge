package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.TestQuestion;
import com.knowgauge.core.model.TestQuestionOption;
import com.knowgauge.core.model.TestQuestionVersion;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AnswerCardinality;
import com.knowgauge.core.model.enums.Language;
import com.knowgauge.core.model.enums.OptionLetter;
import com.knowgauge.core.model.enums.QuestionStatus;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.model.enums.TestDifficulty;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.model.enums.VersionOrigin;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.notification.AccessChangeNotification;
import com.knowgauge.core.port.notification.Notification;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.TestQuestionRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.port.storage.StorageService.StoredObject;
import com.knowgauge.core.port.vectorstore.VectorStore;

/**
 * Deleting a personal workspace with its account (ADR021), against real PostgreSQL schemas; storage, mail and the
 * identity provider are mocked. Each test signs in fresh users, so the workspaces of one test don't meet another's.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TenantDeletionIT {

	private static final String MODEL = "test-embedding-model";
	private static final String ADMIN = "admin-subject";

	private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
			DockerImageName.parse("pgvector/pgvector:pg15").asCompatibleSubstituteFor("postgres"));

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		POSTGRES.start();
		registry.add("spring.datasource.url", () -> url("knowgauge"));
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
		registry.add("kg.pgvector.datasource.url", () -> url("vectors"));
		registry.add("kg.pgvector.datasource.username", POSTGRES::getUsername);
		registry.add("kg.pgvector.datasource.password", POSTGRES::getPassword);
		registry.add("kg.storage.endpoint", () -> "http://localhost:1");
		registry.add("kg.storage.accessKey", () -> "unused");
		registry.add("kg.storage.secretKey", () -> "unused");
		registry.add("kg.security.mode", () -> "oidc");
		registry.add("kg.security.oidc.issuer-uri", () -> "http://localhost:1/realms/knowgauge");
		registry.add("kg.invitations.link-base-url", () -> "http://localhost");
		registry.add("kg.account.admin-emails", () -> ADMIN + "@example.com");
	}

	private static String url(String schema) {
		return "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getFirstMappedPort() + "/"
				+ POSTGRES.getDatabaseName() + "?currentSchema=" + schema;
	}

	@MockitoBean
	private StorageService storage;
	@MockitoBean
	private NotificationSender notificationSender;
	@MockitoBean
	private IdentityProvider identity;

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper json;
	@Autowired
	private UserRepository users;
	@Autowired
	private TenantRepository tenants;
	@Autowired
	private TestRepository tests;
	@Autowired
	private TestQuestionRepository questions;
	@Autowired
	private VectorStore vectorStore;
	@Autowired
	@Qualifier("dataSource")
	private DataSource dataSource;

	private JdbcTemplate jdbc;
	private int run;

	@BeforeEach
	void setUp() {
		jdbc = new JdbcTemplate(dataSource);
		when(storage.put(anyString(), any(), anyLong(), any()))
				.thenAnswer(inv -> new StoredObject(inv.getArgument(0), "etag", null, inv.getArgument(2), "application/pdf"));
		when(identity.isEnabled()).thenReturn(true);
		clearInvocations(storage, identity);
		run++;
	}

	@Test
	void theOwnerDeletesTheirWorkspaceWithEverythingInIt() throws Exception {
		String ana = "ana-" + run;
		String boris = "boris-" + run;
		long anasTenant = signIn(ana);
		long borisTenant = signIn(boris);
		fill(ana, anasTenant);
		fill(boris, borisTenant);
		assertThat(rowsOf(anasTenant)).isNotEmpty();
		long anaId = users.findByExternalId(ana).orElseThrow().getId();

		mvc.perform(delete("/api/tenant").with(user(ana))).andExpect(status().isNoContent());

		assertThat(rowsOf(anasTenant)).isEmpty();
		assertThat(tenants.findById(anasTenant)).isEmpty();
		verify(identity).deleteUser(ana);
		verify(identity, never()).deleteUser(boris);
		assertThat(users.findByExternalId(ana)).isEmpty();
		assertThat(vectorStore.findByTenantIdAndChunkIdAndEmbeddingModel(anasTenant, 1L, MODEL)).isEmpty();
		verify(storage).delete(startsWith(anasTenant + "/"));
		// KG-80: the tenant and user rows stay, marked deleted by Ana, and so does the token usage.
		assertThat(jdbc.queryForObject("SELECT updated_by FROM tenants WHERE id = ? AND deleted",
				Long.class, anasTenant)).isEqualTo(anaId);
		assertThat(jdbc.queryForObject("SELECT email FROM users WHERE id = ? AND deleted", String.class,
				anaId)).isEqualTo(ana + "@example.com");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM token_usage WHERE tenant_id = ?", Integer.class,
				anasTenant)).isPositive();
		verify(storage, never()).delete(startsWith(borisTenant + "/"));

		// Boris keeps everything.
		assertThat(rowsOf(borisTenant)).containsKeys("topics", "documents", "tests", "attempts");
		assertThat(vectorStore.findByTenantIdAndChunkIdAndEmbeddingModel(borisTenant, 1L, MODEL)).isPresent();

		// Ana's token, still valid for a few minutes, signs in nobody: no new account appears.
		mvc.perform(get("/api/me").with(user(ana))).andExpect(status().isUnauthorized());
		assertThat(users.findByExternalId(ana)).isEmpty();
	}

	@Test
	void anAdminDeletesAPersonalWorkspace() throws Exception {
		String carl = "carl-" + run;
		long carlsTenant = signIn(carl);
		fill(carl, carlsTenant);
		signIn(ADMIN);

		mvc.perform(delete("/api/admin/tenants/" + carlsTenant).with(user(ADMIN))).andExpect(status().isNoContent());

		assertThat(rowsOf(carlsTenant)).isEmpty();
		assertThat(users.findByExternalId(carl)).isEmpty();
		verify(identity).deleteUser(carl);
		mvc.perform(delete("/api/admin/tenants/" + carlsTenant).with(user(ADMIN))).andExpect(status().isNotFound());
	}

	@Test
	void nobodyButTheOwnerAndAnAdminDeletesIt() throws Exception {
		String dora = "dora-" + run;
		String eve = "eve-" + run;
		long dorasTenant = signIn(dora);
		signIn(eve);

		mvc.perform(delete("/api/admin/tenants/" + dorasTenant).with(user(eve))).andExpect(status().isForbidden());
		mvc.perform(delete("/api/tenant").header("X-KG-Tenant", dorasTenant).with(user(eve)))
				.andExpect(status().isForbidden());

		assertThat(tenants.findById(dorasTenant)).isPresent();
		assertThat(users.findByExternalId(dora)).isPresent();
		verify(identity, never()).deleteUser(anyString());
	}

	@Test
	void librariesAreNotDeleted() throws Exception {
		signIn(ADMIN);
		long library = tenants.save(Tenant.builder().type(TenantType.LIBRARY).name("Library " + run).build()).getId();

		mvc.perform(delete("/api/admin/tenants/" + library).with(user(ADMIN))).andExpect(status().isConflict());

		assertThat(tenants.findById(library)).isPresent();
	}

	/** KG-51: an organization goes with every member's account; its tenant admin may delete it, its users may not. */
	@Test
	void aTenantAdminDeletesTheirOrganizationWithAllMembers() throws Exception {
		long organization = organization();
		String gina = member("gina-" + run, organization, Role.TENANT_ADMIN);
		String hugo = member("hugo-" + run, organization, Role.TENANT_USER);
		fill(gina, organization);
		long ginaId = users.findByExternalId(gina).orElseThrow().getId();

		mvc.perform(delete("/api/tenant").with(user(hugo))).andExpect(status().isForbidden());
		assertThat(tenants.findById(organization)).isPresent();

		mvc.perform(delete("/api/tenant").with(user(gina))).andExpect(status().isNoContent());

		assertThat(rowsOf(organization)).isEmpty();
		verify(identity).deleteUser(gina);
		verify(identity).deleteUser(hugo);
		assertThat(users.findByExternalId(gina)).isEmpty();
		assertThat(users.findByExternalId(hugo)).isEmpty();
		assertThat(jdbc.queryForObject("SELECT count(*) FROM users WHERE tenant_id = ? AND deleted AND updated_by = ?",
				Integer.class, organization, ginaId)).isEqualTo(2);
		// KG-79: both are told, at the address they had; Gina did it herself.
		assertThat(accessNotifications()).extracting(Notification::recipient).containsExactlyInAnyOrder(gina + "@example.com",
				hugo + "@example.com");
		assertThat(accessNotifications()).allSatisfy(
				n -> assertThat(content(n).ownChange()).isEqualTo(n.recipient().equals(gina + "@example.com")));
		mvc.perform(get("/api/me").with(user(hugo))).andExpect(status().isUnauthorized());
	}

	@Test
	void anAdminDeletesAnOrganizationUnlessAnAdminIsInIt() throws Exception {
		signIn(ADMIN);
		long organization = organization();
		String ivan = member("ivan-" + run, organization, Role.TENANT_USER);

		mvc.perform(delete("/api/admin/tenants/" + organization).with(user(ADMIN))).andExpect(status().isNoContent());

		assertThat(tenants.findById(organization)).isEmpty();
		verify(identity).deleteUser(ivan);

		long withAdmin = organization();
		member("jana-" + run, withAdmin, Role.ADMIN, Role.TENANT_USER);
		mvc.perform(delete("/api/admin/tenants/" + withAdmin).with(user(ADMIN))).andExpect(status().isConflict());
		assertThat(tenants.findById(withAdmin)).isPresent();
	}

	/** KG-68: one user, one workspace. The personal workspace Fay leaves goes with its content; she keeps her account. */
	@Test
	void joiningAnOrganizationDeletesThePersonalWorkspaceLeft() throws Exception {
		String fay = "fay-" + run;
		long faysOldTenant = signIn(fay);
		fill(fay, faysOldTenant);
		signIn(ADMIN);
		long organization = json.readTree(mvc.perform(post("/api/admin/tenants").with(user(ADMIN))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"type\":\"ORGANIZATION\",\"name\":\"Org " + run + "\",\"emails\":[\"" + fay + "@example.com\"]}"))
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).findValue("tenant")
				.findValue("tenantId").asLong();
		String token = jdbc.queryForObject("SELECT public_token FROM tenant_invitations WHERE tenant_id = ?", String.class,
				organization);

		mvc.perform(post("/api/me/tenant-invitations/" + token + "/accept").with(user(fay))).andExpect(status().isOk());

		assertThat(rowsOf(faysOldTenant)).isEmpty();
		verify(storage).delete(startsWith(faysOldTenant + "/"));
		assertThat(users.findByExternalId(fay).orElseThrow().getTenantId()).isEqualTo(organization);
		assertThat(accessNotifications()).isEmpty();
		verify(identity, never()).deleteUser(anyString());
		mvc.perform(get("/api/me").with(user(fay))).andExpect(status().isOk());
	}

	/** KG-77: a member leaves; their account goes, what they created stays and still names them. */
	@Test
	void aMemberLeavesTheOrganizationAndTheirContentStays() throws Exception {
		long organization = organization();
		String kim = member("kim-" + run, organization, Role.TENANT_ADMIN);
		String leo = member("leo-" + run, organization, Role.TENANT_USER);
		fill(kim, organization);
		long leoId = users.findByExternalId(leo).orElseThrow().getId();
		long leosTest = saveTest(organization);
		jdbc.update("UPDATE tests SET created_by = ? WHERE tenant_id = ?", leoId, organization);
		jdbc.update("UPDATE topics SET created_by = ? WHERE tenant_id = ?", leoId, organization);

		// KG-65: not while a test of theirs has attempts, whose results would name someone who is gone.
		mvc.perform(post("/api/me/leave").with(user(leo))).andExpect(status().isConflict());
		verify(identity, never()).deleteUser(leo);

		jdbc.update("UPDATE tests SET created_by = NULL WHERE tenant_id = ? AND id <> ?", organization, leosTest);
		Map<String, Integer> before = rowsOf(organization);

		mvc.perform(post("/api/me/leave").with(user(leo))).andExpect(status().isNoContent());

		verify(identity).deleteUser(leo);
		verify(identity, never()).deleteUser(kim);
		assertThat(users.findByExternalId(leo)).isEmpty();
		assertThat(jdbc.queryForObject("SELECT updated_by FROM users WHERE id = ? AND deleted",
				Long.class, leoId)).isEqualTo(leoId);
		before.computeIfPresent("users", (table, count) -> count - 1);
		assertThat(rowsOf(organization)).isEqualTo(before);
		assertThat(jdbc.queryForObject("SELECT count(*) FROM token_usage WHERE tenant_id = ?", Integer.class,
				organization)).isPositive();
		mvc.perform(get("/api/me").with(user(leo))).andExpect(status().isUnauthorized());

		mvc.perform(get("/api/tests/" + leosTest).with(user(kim))).andExpect(status().isOk())
				.andExpect(jsonPath("$.createdByName").value(leo)).andExpect(jsonPath("$.createdByLeft").value(true));
	}

	/** KG-77: the last tenant admin stays until there is another; a personal workspace is deleted, not left. */
	@Test
	void theLastTenantAdminCannotLeave() throws Exception {
		long organization = organization();
		String mia = member("mia-" + run, organization, Role.TENANT_ADMIN);
		member("ned-" + run, organization, Role.TENANT_VIEWER);

		mvc.perform(post("/api/me/leave").with(user(mia))).andExpect(status().isConflict());
		assertThat(users.findByExternalId(mia)).isPresent();

		member("ola-" + run, organization, Role.TENANT_ADMIN);
		mvc.perform(post("/api/me/leave").with(user(mia))).andExpect(status().isNoContent());
		assertThat(users.findByExternalId(mia)).isEmpty();

		String pia = "pia-" + run;
		signIn(pia);
		mvc.perform(post("/api/me/leave").with(user(pia))).andExpect(status().isConflict());
		verify(identity, never()).deleteUser(pia);
	}

	/** KG-65: a tenant admin removes a user; the account goes, what the user created stays. */
	@Test
	void aTenantAdminRemovesAUserAndTheirContentStays() throws Exception {
		long organization = organization();
		String quinn = member("quinn-" + run, organization, Role.TENANT_ADMIN);
		String rosa = member("rosa-" + run, organization, Role.TENANT_USER);
		fill(quinn, organization);
		long quinnId = users.findByExternalId(quinn).orElseThrow().getId();
		long rosaId = users.findByExternalId(rosa).orElseThrow().getId();
		jdbc.update("UPDATE topics SET created_by = ? WHERE tenant_id = ?", rosaId, organization);
		Map<String, Integer> before = rowsOf(organization);
		mvc.perform(get("/api/tenant/users").with(user(quinn))).andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + rosaId + ")].hasTestsWithAttempts").value(false));

		mvc.perform(delete("/api/tenant/users/" + rosaId).with(user(rosa))).andExpect(status().isForbidden());
		mvc.perform(delete("/api/tenant/users/" + rosaId).with(user(quinn))).andExpect(status().isNoContent());

		verify(identity).deleteUser(rosa);
		assertThat(users.findByExternalId(rosa)).isEmpty();
		assertThat(jdbc.queryForObject("SELECT updated_by FROM users WHERE id = ? AND deleted",
				Long.class, rosaId)).isEqualTo(quinnId);
		assertThat(accessNotifications()).singleElement().satisfies(notification -> {
			assertThat(notification.recipient()).isEqualTo(rosa + "@example.com");
			assertThat(content(notification).change()).isEqualTo(AccessChange.REMOVED);
			assertThat(content(notification).changedBy()).isEqualTo(quinn);
		});
		before.computeIfPresent("users", (table, count) -> count - 1);
		assertThat(rowsOf(organization)).isEqualTo(before);
		mvc.perform(get("/api/me").with(user(rosa))).andExpect(status().isUnauthorized());
		mvc.perform(delete("/api/tenant/users/" + rosaId).with(user(quinn))).andExpect(status().isNotFound());
	}

	/** KG-65: never yourself, an application admin or a user whose tests have attempts (deactivated instead). */
	@Test
	void someUsersCannotBeRemoved() throws Exception {
		long organization = organization();
		String sam = member("sam-" + run, organization, Role.TENANT_ADMIN);
		String tia = member("tia-" + run, organization, Role.TENANT_USER);
		String admin = member("uma-" + run, organization, Role.TENANT_ADMIN, Role.ADMIN);
		fill(sam, organization);
		long samId = users.findByExternalId(sam).orElseThrow().getId();
		long tiaId = users.findByExternalId(tia).orElseThrow().getId();
		long adminId = users.findByExternalId(admin).orElseThrow().getId();
		jdbc.update("UPDATE tests SET created_by = ? WHERE tenant_id = ?", tiaId, organization);

		mvc.perform(get("/api/tenant/users").with(user(sam))).andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + tiaId + ")].hasTestsWithAttempts").value(true));
		for (long userId : List.of(samId, tiaId, adminId)) {
			mvc.perform(delete("/api/tenant/users/" + userId).with(user(sam))).andExpect(status().isConflict());
		}

		verify(identity, never()).deleteUser(anyString());
		assertThat(users.findByTenantId(organization)).hasSize(3);
	}

	// ---------------- helpers ----------------

	/** The notifications about changed access sent so far (KG-79). */
	private List<Notification> accessNotifications() {
		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<Notification>> sent = ArgumentCaptor.forClass(List.class);
		verify(notificationSender, atLeast(0)).sendAll(sent.capture());
		return sent.getAllValues().stream().flatMap(List::stream).toList();
	}

	private static AccessChangeNotification content(Notification notification) {
		return (AccessChangeNotification) notification.content();
	}

	/** A topic, an ingested-looking document with an embedding, a published test with an attempt and an invitation. */
	private void fill(String subject, long tenant) throws Exception {
		long topic = id(subject, post("/api/content/topics").contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Topic of " + subject + "\"}"));
		long document = id(subject, multipart("/api/content/documents")
				.file(new MockMultipartFile("file", subject + ".pdf", "application/pdf", subject.getBytes()))
				.file(new MockMultipartFile("meta", "", "application/json",
						("{\"topicId\":" + topic + ",\"title\":\"Document\"}").getBytes())));
		float[] vector = new float[1536];
		vector[0] = 1f;
		vectorStore.save(ChunkEmbedding.builder().tenantId(tenant).topicId(topic).documentId(document)
				.documentVersion(1).chunkId(1L).chunkChecksum("c").embedding(vector).embeddingModel(MODEL).build());

		long test = saveTest(tenant);
		id(subject, post("/api/tests/" + test + "/attempts"));
		mvc.perform(post("/api/tests/" + test + "/invitations").with(user(subject))
				.contentType(MediaType.APPLICATION_JSON).content("{\"emails\":[\"guest@example.com\"]}"))
				.andExpect(status().isOk());
		jdbc.update("INSERT INTO token_usage (tenant_id, occurred_at, purpose, model, input_tokens, output_tokens)"
				+ " VALUES (?, now(), 'TEST_GENERATION', 'model', 1, 1)", tenant);
		String key = jdbc.queryForObject(
				"SELECT setting_key FROM setting_config_owners WHERE setting_owner = 'TENANT' LIMIT 1", String.class);
		jdbc.update("INSERT INTO settings (setting_owner, owner_id, setting_key, setting_value) VALUES ('TENANT', ?, ?, '1')"
				+ " ON CONFLICT DO NOTHING", tenant, key);
	}

	private long saveTest(long tenant) {
		long testId = tests.save(com.knowgauge.core.model.Test.builder().tenantId(tenant).name("Test")
				.status(TestStatus.PUBLISHED).difficulty(TestDifficulty.MEDIUM)
				.coverageMode(TestCoverageMode.BALANCED_PER_DOC_CHUNKS).avoidRepeats(false).questionCount(1)
				.minMultipleCorrectQuestionsCount(0).answerCardinality(AnswerCardinality.SINGLE_CORRECT)
				.language(Language.EN).generationParams(Map.of()).build()).getId();
		TestQuestionVersion content = new TestQuestionVersion();
		content.setTenantId(tenant);
		content.setVersionNo(1);
		content.setOrigin(VersionOrigin.GENERATED);
		content.setQuestionText("Which one?");
		content.setSourceChunkIds(List.of());
		content.setCreatedAt(Instant.now());
		for (OptionLetter letter : OptionLetter.values()) {
			content.addOption(TestQuestionOption.builder().letter(letter).text("Option " + letter)
					.correct(letter == OptionLetter.A).build());
		}
		questions.saveNewWithInitialVersions(List.of(TestQuestion.builder().tenantId(tenant).testId(testId)
				.questionIndex(0).status(QuestionStatus.OK).currentVersion(content).build()));
		return testId;
	}

	/**
	 * Rows that still belong to the tenant, by table: every table of the main schema with a tenant id column, the
	 * tenant itself, its users and its settings. A table added later is checked without changing this test. Users and
	 * the tenant count only while not marked deleted, and the token usage, which stays, not at all (KG-80).
	 */
	private Map<String, Integer> rowsOf(long tenant) {
		Map<String, Integer> rows = new java.util.TreeMap<>();
		List<String> tables = jdbc.queryForList("SELECT table_name FROM information_schema.columns"
				+ " WHERE table_schema = 'knowgauge' AND column_name = 'tenant_id'", String.class);
		for (String table : tables) {
			if (table.equals("token_usage") || table.equals("audit_events")) {
				continue;
			}
			String live = table.equals("users") ? " AND NOT deleted" : "";
			count(rows, table, "SELECT count(*) FROM " + table + " WHERE tenant_id = ?" + live, tenant);
		}
		count(rows, "tenants", "SELECT count(*) FROM tenants WHERE id = ? AND NOT deleted", tenant);
		count(rows, "settings", "SELECT count(*) FROM settings WHERE setting_owner = 'TENANT' AND owner_id = ?", tenant);
		return rows;
	}

	private void count(Map<String, Integer> rows, String table, String sql, long tenant) {
		Integer count = jdbc.queryForObject(sql, Integer.class, tenant);
		if (count != null && count > 0) {
			rows.put(table, count);
		}
	}

	private long organization() {
		return tenants.save(Tenant.builder().type(TenantType.ORGANIZATION).name("Org " + run + "-" + System.nanoTime())
				.build()).getId();
	}

	/** A user already in {@code organization}, as after accepting an invitation, who has not signed in yet. */
	private String member(String subject, long organization, Role... roles) {
		users.save(User.builder().externalId(subject).tenantId(organization).roles(EnumSet.copyOf(List.of(roles)))
				.email(subject + "@example.com").displayName(subject).build());
		return subject;
	}

	private long signIn(String subject) throws Exception {
		mvc.perform(get("/api/me").with(user(subject))).andExpect(status().isOk());
		return users.findByExternalId(subject).orElseThrow().getTenantId();
	}

	private long id(String subject, MockHttpServletRequestBuilder builder) throws Exception {
		String body = mvc.perform(builder.with(user(subject))).andExpect(status().isCreated()).andReturn().getResponse()
				.getContentAsString();
		return json.readTree(body).findValue("id").asLong();
	}

	private static RequestPostProcessor user(String subject) {
		return jwt().jwt(token -> token.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true).claim("name", subject));
	}
}
