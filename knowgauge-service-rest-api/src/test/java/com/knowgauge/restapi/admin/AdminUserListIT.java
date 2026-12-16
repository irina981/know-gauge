package com.knowgauge.restapi.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AnswerCardinality;
import com.knowgauge.core.model.enums.Language;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.model.enums.TestDifficulty;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.notification.AccessChangeMailer;
import com.knowgauge.core.port.notification.InvitationMailer;
import com.knowgauge.core.port.notification.TenantInvitationMailer;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;

/** The admin list of all users (KG-76), against real PostgreSQL: its filters, sorting and counts. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminUserListIT {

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
	private InvitationMailer mailer;
	@MockitoBean
	private IdentityProvider identity;
	@MockitoBean
	private TenantInvitationMailer tenantMailer;
	@MockitoBean
	private AccessChangeMailer accessMailer;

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
	@Qualifier("dataSource")
	private DataSource dataSource;

	private JdbcTemplate jdbc;
	private static int run;
	private long organization;
	private String gina;
	private String hugo;

	@BeforeEach
	void setUp() throws Exception {
		jdbc = new JdbcTemplate(dataSource);
		run++;
		signIn(ADMIN);
		organization = tenants.save(Tenant.builder().type(TenantType.ORGANIZATION).name("Org " + run + "-" + System.nanoTime())
				.build()).getId();
		gina = member("gina-" + run, Role.TENANT_ADMIN);
		hugo = member("hugo-" + run, Role.TENANT_USER);
		long hugoId = users.findByExternalId(hugo).orElseThrow().getId();
		jdbc.update("INSERT INTO token_usage (tenant_id, user_id, occurred_at, purpose, model, input_tokens, output_tokens)"
				+ " VALUES (?, ?, now(), 'TEST_GENERATION', 'model', 3, 2)", organization, hugoId);
		// Last month's tokens do not count.
		jdbc.update("INSERT INTO token_usage (tenant_id, user_id, occurred_at, purpose, model, input_tokens, output_tokens)"
				+ " VALUES (?, ?, now() - interval '40 days', 'TEST_GENERATION', 'model', 100, 100)", organization, hugoId);
		long test = tests.save(com.knowgauge.core.model.Test.builder().tenantId(organization).name("Hugo's test")
				.status(TestStatus.GENERATED).difficulty(TestDifficulty.MEDIUM)
				.coverageMode(TestCoverageMode.BALANCED_PER_DOC_CHUNKS).avoidRepeats(false).questionCount(1)
				.minMultipleCorrectQuestionsCount(0).answerCardinality(AnswerCardinality.SINGLE_CORRECT)
				.language(Language.EN).generationParams(Map.of()).build()).getId();
		jdbc.update("UPDATE tests SET created_by = ? WHERE id = ?", hugoId, test);
	}

	@Test
	void listsTheUsersOfAWorkspaceWithTheirRolesAndThisMonthsActivity() throws Exception {
		JsonNode page = list("tenantId=" + organization + "&sort=name");

		assertThat(page.findValue("totalElements").asLong()).isEqualTo(2);
		assertThat(names(page)).containsExactly(gina, hugo);
		JsonNode hugoRow = page.get("content").get(1);
		assertThat(hugoRow.get("email").asText()).isEqualTo(hugo + "@example.com");
		assertThat(hugoRow.get("tenantId").asLong()).isEqualTo(organization);
		assertThat(hugoRow.get("tenantType").asText()).isEqualTo("ORGANIZATION");
		assertThat(hugoRow.get("roles").toString()).isEqualTo("[\"TENANT_USER\"]");
		assertThat(hugoRow.get("testsThisMonth").asLong()).isEqualTo(1);
		assertThat(hugoRow.get("tokensThisMonth").asLong()).isEqualTo(5);
		assertThat(page.get("content").get(0).get("tokensThisMonth").asLong()).isZero();
		assertThat(hugoRow.get("defaultAdmin").asBoolean(true)).isFalse();
	}

	@Test
	void filtersBySearchRoleAndAdmin() throws Exception {
		assertThat(names(list("search=" + hugo.toUpperCase()))).containsExactly(hugo);
		assertThat(names(list("search=" + hugo + "@example"))).containsExactly(hugo);
		assertThat(names(list("tenantId=" + organization + "&role=tenant_admin"))).containsExactly(gina);
		assertThat(names(list("tenantId=" + organization + "&admin=false"))).containsExactly(gina, hugo);
		assertThat(names(list("tenantId=" + organization + "&admin=true"))).isEmpty();

		JsonNode admins = list("admin=true&size=100");
		assertThat(names(admins)).contains(ADMIN);
		admins.get("content").forEach(row -> assertThat(row.get("roles").toString()).contains("ADMIN"));
		assertThat(list("search=" + ADMIN).get("content").get(0).get("defaultAdmin").asBoolean()).isTrue();
	}

	@Test
	void sortsByUsageOnTheServer() throws Exception {
		assertThat(names(list("tenantId=" + organization + "&sort=usage,desc"))).containsExactly(hugo, gina);
		assertThat(names(list("tenantId=" + organization + "&sort=tests,asc"))).containsExactly(gina, hugo);
	}

	@Test
	void leavesOutTheSystemUserAndDeletedUsers() throws Exception {
		jdbc.update("UPDATE users SET deleted = TRUE WHERE external_id = ?", gina);

		assertThat(names(list("tenantId=" + organization))).containsExactly(hugo);
		list("size=1000").get("content").forEach(row -> assertThat(row.get("userId").asLong()).isNotZero());
	}

	@Test
	void anUnknownSortOrRoleIsABadRequest() throws Exception {
		mvc.perform(get("/api/admin/users?sort=externalId").with(user(ADMIN))).andExpect(status().isBadRequest());
		mvc.perform(get("/api/admin/users?role=OWNER").with(user(ADMIN))).andExpect(status().isBadRequest());
	}

	@Test
	void onlyAnAdminListsUsers() throws Exception {
		mvc.perform(get("/api/admin/users").with(user(gina))).andExpect(status().isForbidden());
	}

	// ---------------- helpers ----------------

	private JsonNode list(String query) throws Exception {
		return json.readTree(mvc.perform(get("/api/admin/users?" + query).with(user(ADMIN))).andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString());
	}

	private static List<String> names(JsonNode page) {
		List<String> names = new ArrayList<>();
		page.get("content").forEach(row -> names.add(row.get("displayName").asText()));
		return names;
	}

	/** A user already in the organization, as after accepting an invitation, who has not signed in yet. */
	private String member(String subject, Role... roles) {
		users.save(User.builder().externalId(subject).tenantId(organization).roles(EnumSet.copyOf(List.of(roles)))
				.email(subject + "@example.com").displayName(subject).build());
		return subject;
	}

	private void signIn(String subject) throws Exception {
		mvc.perform(get("/api/me").with(user(subject))).andExpect(status().isOk());
	}

	private static RequestPostProcessor user(String subject) {
		return jwt().jwt(token -> token.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true).claim("name", subject));
	}
}
