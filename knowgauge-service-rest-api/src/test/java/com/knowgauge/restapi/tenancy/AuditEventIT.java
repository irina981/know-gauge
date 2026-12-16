package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.TenantLimits;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.core.port.repository.AuditEventRepository;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.service.settings.ConfigKeys;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.service.tenant.TenantProvisioningService;

/**
 * Every change to a user or tenant leaves its audit event (KG-78, ADR024), against real PostgreSQL; storage, mail and
 * the identity provider are mocked. Each test makes its own users and workspaces.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuditEventIT {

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

	/** One row of {@code audit_events}; details as JSON. */
	private record Event(long actor, String action, String type, long object, Long tenant, JsonNode details) {
	}

	@MockitoBean
	private StorageService storage;
	@MockitoBean
	private NotificationSender notificationSender;
	@MockitoBean
	private IdentityProvider identity;
	@MockitoSpyBean
	private AuditEventRepository auditEvents;

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper json;
	@Autowired
	private UserRepository users;
	@Autowired
	private TenantRepository tenants;
	@Autowired
	private TenantSettingsService tenantSettings;
	@Autowired
	private TenantProvisioningService provisioning;
	@Autowired
	private ExecutionContext executionContext;
	@Autowired
	@Qualifier("dataSource")
	private DataSource dataSource;

	private JdbcTemplate jdbc;
	private String run;

	@BeforeEach
	void setUp() {
		jdbc = new JdbcTemplate(dataSource);
		when(identity.isEnabled()).thenReturn(true);
		run = Long.toString(System.nanoTime());
	}

	@Test
	void theFirstSignInCreatesAUserAndTheirWorkspace() throws Exception {
		long ana = signIn("ana-" + run);
		long tenant = tenantOf(ana);

		assertThat(of("TENANT", tenant)).singleElement().satisfies(e -> {
			assertThat(e.actor()).isZero();
			assertThat(e.action()).isEqualTo("CREATE");
			assertThat(e.details()).isEqualTo(json.readTree("{\"type\":{\"from\":null,\"to\":\"PERSONAL\"}}"));
		});
		assertThat(of("USER", ana)).singleElement().satisfies(e -> {
			assertThat(e.action()).isEqualTo("CREATE");
			assertThat(e.tenant()).isEqualTo(tenant);
			assertThat(e.details().at("/role/to").asText()).isEqualTo("TENANT_ADMIN");
		});

		// Signing in again changes only last_seen_at.
		signIn("ana-" + run);
		assertThat(of("USER", ana)).hasSize(1);
	}

	@Test
	void becomingAnAdminAtSignInIsRecordedWithTheLimits() throws Exception {
		long admin = signIn(ADMIN);

		assertThat(of("USER", admin)).first().satisfies(e -> assertThat(e.details().at("/admin/to").asBoolean()).isTrue());
		assertThat(of("TENANT", tenantOf(admin))).extracting(Event::action).startsWith("CREATE", "UPDATE");
	}

	@Test
	void aChangedRoleIsRecordedAndOnlyTheRole() throws Exception {
		long organization = organization();
		long ana = member("ana-" + run, organization, Role.TENANT_ADMIN);
		long ben = member("ben-" + run, organization, Role.TENANT_USER);
		mvc.perform(post("/api/tenant/users/" + ben + "/deactivate").with(user("ana-" + run)))
				.andExpect(status().isNoContent());

		changeRole("ana-" + run, ben, "TENANT_VIEWER").andExpect(status().is2xxSuccessful());
		changeRole("ana-" + run, ben, "TENANT_VIEWER").andExpect(status().is2xxSuccessful());

		assertThat(of("USER", ben)).hasSize(2);
		assertThat(of("USER", ben).get(0)).isEqualTo(new Event(ana, "UPDATE", "USER", ben, organization,
				json.readTree("{\"active\":{\"from\":true,\"to\":false}}")));
		// The user stays deactivated: saving the role must not look like a reactivation.
		assertThat(of("USER", ben).get(1)).isEqualTo(new Event(ana, "UPDATE", "USER", ben, organization,
				json.readTree("{\"role\":{\"from\":\"TENANT_USER\",\"to\":\"TENANT_VIEWER\"}}")));
	}

	@Test
	void grantingAndRevokingAdminIsRecorded() throws Exception {
		long admin = signIn(ADMIN);
		long ana = signIn("ana-" + run);

		mvc.perform(put("/api/admin/users/" + ana + "/roles/ADMIN").with(user(ADMIN))).andExpect(status().is2xxSuccessful());
		mvc.perform(delete("/api/admin/users/" + ana + "/roles/ADMIN").with(user(ADMIN)))
				.andExpect(status().is2xxSuccessful());

		List<Event> events = of("USER", ana);
		assertThat(events).hasSize(3);
		assertThat(events.get(1).actor()).isEqualTo(admin);
		assertThat(events.get(1).details()).isEqualTo(json.readTree("{\"admin\":{\"from\":false,\"to\":true}}"));
		assertThat(events.get(2).details()).isEqualTo(json.readTree("{\"admin\":{\"from\":true,\"to\":false}}"));
		assertThat(of("TENANT", tenantOf(ana)).get(1).details().has(TenantLimits.STORAGE_MB)).isTrue();
	}

	@Test
	void removingAndLeavingAreDeletions() throws Exception {
		long organization = organization();
		long ana = member("ana-" + run, organization, Role.TENANT_ADMIN);
		long ben = member("ben-" + run, organization, Role.TENANT_USER);
		long cleo = member("cleo-" + run, organization, Role.TENANT_USER);

		mvc.perform(delete("/api/tenant/users/" + ben).with(user("ana-" + run))).andExpect(status().isNoContent());
		mvc.perform(post("/api/me/leave").with(user("cleo-" + run))).andExpect(status().isNoContent());

		assertThat(of("USER", ben)).containsExactly(new Event(ana, "DELETE", "USER", ben, organization, null));
		assertThat(of("USER", cleo)).containsExactly(new Event(cleo, "DELETE", "USER", cleo, organization, null));
	}

	@Test
	void joiningMovesTheUserAndTheOrganizationTheyLeaveSeesOnlyThat() throws Exception {
		long before = organization();
		long ana = member("ana-" + run, before, Role.TENANT_USER);
		long owner = signIn("owner-" + run);
		long after = executionContext.callAs(tenantOf(owner), OptionalLong.of(owner), () -> provisioning
				.create(TenantType.ORGANIZATION, "Acme " + run, List.of("ana-" + run + "@example.com"), null)).tenant()
				.tenantId();
		assertThat(of("TENANT", after)).singleElement()
				.satisfies(e -> assertThat(List.of(e.actor(), e.action())).isEqualTo(List.of(owner, "CREATE")));
		String token = jdbc.queryForObject("SELECT public_token FROM tenant_invitations WHERE tenant_id = ?",
				String.class, after);

		mvc.perform(post("/api/me/tenant-invitations/" + token + "/accept").with(user("ana-" + run)))
				.andExpect(status().isOk());

		String moved = "\"tenant\":{\"from\":" + before + ",\"to\":" + after + "}";
		assertThat(of("USER", ana)).containsExactly(
				new Event(ana, "UPDATE", "USER", ana, before, json.readTree("{" + moved + "}")),
				new Event(ana, "UPDATE", "USER", ana, after, json.readTree("{" + moved
						+ ",\"role\":{\"from\":\"TENANT_USER\",\"to\":\"TENANT_ADMIN\"}}")));
	}

	@Test
	void aDeletedWorkspaceKeepsItsEventsAndEveryUserGetsOne() throws Exception {
		signIn(ADMIN);
		long organization = organization();
		long ana = member("ana-" + run, organization, Role.TENANT_ADMIN);
		long ben = member("ben-" + run, organization, Role.TENANT_USER);

		mvc.perform(delete("/api/tenant").with(user("ana-" + run))).andExpect(status().isNoContent());

		assertThat(of("TENANT", organization))
				.containsExactly(new Event(ana, "DELETE", "TENANT", organization, organization, null));
		assertThat(of("USER", ana)).containsExactly(new Event(ana, "DELETE", "USER", ana, organization, null));
		assertThat(of("USER", ben)).containsExactly(new Event(ana, "DELETE", "USER", ben, organization, null));
	}

	@Test
	void changedLimitsAreRecordedWithOldAndNewValues() throws Exception {
		long organization = organization();
		executionContext.runAs(organization, OptionalLong.of(1L), () -> {
			tenantSettings.setAll(organization, Map.of(TenantLimits.QUESTIONS_PER_TEST, "15"));
			tenantSettings.setAll(organization, Map.of(TenantLimits.QUESTIONS_PER_TEST, "15"));
			tenantSettings.setAll(organization, Map.of(TenantLimits.QUESTIONS_PER_TEST, "30"));
			tenantSettings.resetAll(organization);
		});

		String key = "{\"" + TenantLimits.QUESTIONS_PER_TEST + "\":";
		assertThat(of("TENANT", organization)).extracting(Event::details).containsExactly(
				json.readTree(key + "{\"from\":null,\"to\":\"15\"}}"),
				json.readTree(key + "{\"from\":\"15\",\"to\":\"30\"}}"),
				json.readTree(key + "{\"from\":\"30\",\"to\":null}}"));
	}

	@Test
	void withoutItsEventTheChangeIsNotSaved() throws Exception {
		long organization = organization();
		doThrow(new IllegalStateException("no audit")).when(auditEvents).appendAll(any());

		assertThatThrownBy(() -> executionContext.runAs(organization, OptionalLong.of(1L), () -> tenantSettings
				.setAll(organization, Map.of(TenantLimits.QUESTIONS_PER_TEST, "15")))).hasMessage("no audit");

		reset(auditEvents);
		assertThat(tenantSettings.ownValues(organization)).isEmpty();
	}

	@Test
	void oldEventsAreDeleted() throws Exception {
		long ana = signIn("ana-" + run);
		Instant yearAgo = Instant.now().minus(365, ChronoUnit.DAYS);
		jdbc.update("UPDATE audit_events SET occurred_at = now() - interval '2 years' WHERE object_type = 'USER'"
				+ " AND object_id = ?", ana);

		assertThat(auditEvents.deleteOccurredBefore(yearAgo)).isEqualTo(1);

		assertThat(of("USER", ana)).isEmpty();
		assertThat(of("TENANT", tenantOf(ana))).hasSize(1);
	}

	// ---------------- reading ----------------

	@Test
	void anAdminFiltersAndPagesEveryTenantsEvents() throws Exception {
		signIn(ADMIN);
		long organization = organization();
		long ana = member("ana-" + run, organization, Role.TENANT_ADMIN);
		long ben = member("ben-" + run, organization, Role.TENANT_USER);
		Instant start = Instant.now();
		changeRole("ana-" + run, ben, "TENANT_VIEWER").andExpect(status().isNoContent());
		mvc.perform(delete("/api/tenant/users/" + ben).with(user("ana-" + run))).andExpect(status().isNoContent());
		String all = "/api/admin/audit-events?tenantId=" + organization;

		JsonNode newest = page(ADMIN, all + "&size=1");
		assertThat(newest.at("/page/totalElements").asInt()).isEqualTo(2);
		assertThat(newest.get("content")).singleElement().satisfies(e -> {
			assertThat(e.get("action").asText()).isEqualTo("DELETE");
			assertThat(e.get("actorType").asText()).isEqualTo("USER");
			assertThat(e.get("actorUserId").asLong()).isEqualTo(ana);
			assertThat(e.get("actorName").asText()).isEqualTo("ana-" + run);
			// The deleted user keeps their last known name.
			assertThat(e.get("objectName").asText()).isEqualTo("ben-" + run);
			assertThat(e.get("objectDeleted").asBoolean()).isTrue();
			assertThat(e.get("tenantName").asText()).startsWith("Org ");
			assertThat(e.get("changes")).isEmpty();
		});
		assertThat(page(ADMIN, all + "&sort=occurredAt,asc").at("/content/0/changes")).singleElement()
				.isEqualTo(json.readTree("{\"name\":\"role\",\"label\":null,\"from\":\"TENANT_USER\",\"to\":\"TENANT_VIEWER\"}"));

		assertThat(total(ADMIN, all + "&action=UPDATE")).isEqualTo(1);
		assertThat(total(ADMIN, all + "&actor=ANA-" + run)).isEqualTo(2);
		assertThat(total(ADMIN, all + "&actor=ben-" + run)).isZero();
		assertThat(total(ADMIN, all + "&objectType=USER&object=ben-" + run)).isEqualTo(2);
		assertThat(total(ADMIN, all + "&objectType=TENANT")).isZero();
		assertThat(total(ADMIN, all + "&from=" + start + "&to=" + Instant.now().plusSeconds(60))).isEqualTo(2);
		assertThat(total(ADMIN, all + "&to=" + start)).isZero();
		mvc.perform(get(all + "&action=RENAME").with(user(ADMIN))).andExpect(status().isBadRequest());
		mvc.perform(get(all + "&sort=actor").with(user(ADMIN))).andExpect(status().isBadRequest());
	}

	@Test
	void anOrganizationSeesNeitherLimitsNorTheAdminNorOtherWorkspaces() throws Exception {
		long admin = signIn(ADMIN);
		long elsewhere = organization();
		member("ben-" + run, elsewhere, Role.TENANT_USER);
		long organization = executionContext.callAs(tenantOf(admin), OptionalLong.of(admin), () -> provisioning
				.create(TenantType.ORGANIZATION, "Acme " + run, List.of("ben-" + run + "@example.com"), null)).tenant()
				.tenantId();
		member("ana-" + run, organization, Role.TENANT_ADMIN);
		executionContext.runAs(organization, OptionalLong.of(admin), () -> {
			tenantSettings.setAll(organization, Map.of(TenantLimits.QUESTIONS_PER_TEST, "15"));
			tenantSettings.setAll(organization,
					Map.of(TenantLimits.QUESTIONS_PER_TEST, "20", ConfigKeys.QUESTION_COUNT, "7"));
		});
		String token = jdbc.queryForObject("SELECT public_token FROM tenant_invitations WHERE tenant_id = ?",
				String.class, organization);
		mvc.perform(post("/api/me/tenant-invitations/" + token + "/accept").with(user("ben-" + run)))
				.andExpect(status().isOk());

		JsonNode log = page("ana-" + run, "/api/tenant/audit-events");

		// The event with only a limit is left out, and counted out.
		assertThat(log.at("/page/totalElements").asInt()).isEqualTo(3);
		JsonNode joined = log.at("/content/0");
		assertThat(joined.get("actorName").asText()).isEqualTo("ben-" + run);
		assertThat(joined.get("changes").get(1)).isEqualTo(
				json.readTree("{\"name\":\"tenant\",\"label\":null,\"from\":null,\"to\":\"Acme " + run + "\"}"));
		JsonNode configured = log.at("/content/1");
		assertThat(configured.get("actorType").asText()).isEqualTo("ADMINISTRATOR");
		assertThat(configured.get("actorName").isNull()).isTrue();
		assertThat(configured.get("actorUserId").isNull()).isTrue();
		assertThat(configured.get("changes")).singleElement()
				.satisfies(c -> assertThat(c.get("name").asText()).isEqualTo(ConfigKeys.QUESTION_COUNT));
		assertThat(log.toString()).doesNotContain(ADMIN).doesNotContain(TenantLimits.QUESTIONS_PER_TEST);
		// Nor can the filter be used to find out who it was.
		assertThat(total("ana-" + run, "/api/tenant/audit-events?actor=" + ADMIN)).isZero();

		assertThat(total(ADMIN, "/api/admin/audit-events?tenantId=" + organization + "&actor=" + ADMIN)).isEqualTo(3);
		mvc.perform(get("/api/admin/audit-events").with(user("ana-" + run))).andExpect(status().isForbidden());

		// The organization Ben left sees that he left, not where to, and still names him.
		member("cleo-" + run, elsewhere, Role.TENANT_ADMIN);
		assertThat(page("cleo-" + run, "/api/tenant/audit-events").get("content")).singleElement().satisfies(e -> {
			assertThat(e.get("actorName").asText()).isEqualTo("ben-" + run);
			assertThat(e.at("/changes/0/from").asText()).startsWith("Org ");
			assertThat(e.at("/changes/0/to").isNull()).isTrue();
			assertThat(e.toString()).doesNotContain("Acme");
		});
	}

	@Test
	void onlyTheAdminsOfAnOrganizationReadItsEvents() throws Exception {
		long organization = organization();
		member("ana-" + run, organization, Role.TENANT_USER);
		signIn("owner-" + run);

		mvc.perform(get("/api/tenant/audit-events").with(user("ana-" + run))).andExpect(status().isForbidden());
		// A personal workspace has no log of its own.
		mvc.perform(get("/api/tenant/audit-events").with(user("owner-" + run))).andExpect(status().isForbidden());
	}

	// ---------------- helpers ----------------

	private JsonNode page(String caller, String path) throws Exception {
		return json.readTree(mvc.perform(get(path).with(user(caller))).andExpect(status().isOk()).andReturn()
				.getResponse().getContentAsString());
	}

	private int total(String caller, String path) throws Exception {
		return page(caller, path).at("/page/totalElements").asInt();
	}

	private List<Event> of(String type, long id) {
		return jdbc.query("SELECT * FROM audit_events WHERE object_type = ? AND object_id = ? ORDER BY occurred_at, id",
				(rs, row) -> {
					try {
						String details = rs.getString("details");
						return new Event(rs.getLong("actor_user_id"), rs.getString("action"), rs.getString("object_type"),
								rs.getLong("object_id"), rs.getObject("tenant_id", Long.class),
								details == null ? null : json.readTree(details));
					} catch (com.fasterxml.jackson.core.JsonProcessingException e) {
						throw new IllegalStateException(e);
					}
				}, type, id);
	}

	private org.springframework.test.web.servlet.ResultActions changeRole(String caller, long userId, String role)
			throws Exception {
		return mvc.perform(put("/api/tenant/users/" + userId + "/role").with(user(caller))
				.contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"" + role + "\"}"));
	}

	private long organization() {
		return tenants.save(Tenant.builder().type(TenantType.ORGANIZATION).name("Org " + System.nanoTime()).build())
				.getId();
	}

	/** A user already in {@code tenant}; saved past the services, so without an event. */
	private long member(String subject, long tenant, Role... roles) {
		return users.save(User.builder().externalId(subject).tenantId(tenant).roles(EnumSet.copyOf(List.of(roles)))
				.email(subject + "@example.com").displayName(subject).build()).getId();
	}

	private long signIn(String subject) throws Exception {
		mvc.perform(get("/api/me").with(user(subject))).andExpect(status().isOk());
		return users.findByExternalId(subject).orElseThrow().getId();
	}

	private long tenantOf(long userId) {
		return users.findById(userId).orElseThrow().getTenantId();
	}

	private static RequestPostProcessor user(String subject) {
		return jwt().jwt(token -> token.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true).claim("name", subject));
	}
}
