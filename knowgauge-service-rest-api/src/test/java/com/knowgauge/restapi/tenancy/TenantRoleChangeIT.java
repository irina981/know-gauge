package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.knowgauge.core.exception.NotificationDeliveryException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.notification.AccessChangeNotification;
import com.knowgauge.core.port.notification.Notification;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;

/**
 * A tenant admin changes a user's role in their organization (KG-75), against real PostgreSQL; storage, mail and the
 * identity provider are mocked. Each test makes its own organization.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TenantRoleChangeIT {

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
	private UserRepository users;
	@Autowired
	private TenantRepository tenants;

	private int run;

	@BeforeEach
	void setUp() {
		run++;
	}

	@Test
	void aTenantAdminChangesARoleAndItAppliesAtOnce() throws Exception {
		long organization = organization();
		String ana = member("ana-" + run, organization, Role.TENANT_ADMIN);
		String ben = member("ben-" + run, organization, Role.TENANT_ADMIN);
		long benId = idOf(ben);

		// Ben's token is in use (and his account cached) before he loses the role.
		mvc.perform(get("/api/tenant/users").with(user(ben))).andExpect(status().isOk());
		mvc.perform(role(benId, "TENANT_VIEWER").with(user(ana))).andExpect(status().isNoContent());

		assertThat(users.findById(benId).orElseThrow().getRoles()).containsExactly(Role.TENANT_VIEWER);
		mvc.perform(get("/api/tenant/users").with(user(ben))).andExpect(status().isForbidden());
		mvc.perform(get("/api/tenant/users").with(user(ana))).andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + benId + ")].roles[0]").value("TENANT_VIEWER"));
		// KG-79: Ben is told, by whom and whom to ask.
		assertThat(accessNotifications()).singleElement().satisfies(notification -> {
			assertThat(notification.recipient()).isEqualTo(ben + "@example.com");
			assertThat(content(notification).change()).isEqualTo(AccessChange.ROLE_CHANGED);
			assertThat(content(notification).role()).isEqualTo(Role.TENANT_VIEWER);
			assertThat(content(notification).changedBy()).isEqualTo(ana);
			assertThat(content(notification).contactAddress()).isEqualTo(ana + "@example.com");
		});
	}

	@Test
	void aFailedEmailDoesNotUndoTheChange() throws Exception {
		long organization = organization();
		String gina = member("gina-" + run, organization, Role.TENANT_ADMIN);
		String hugo = member("hugo-" + run, organization, Role.TENANT_USER);
		doThrow(new NotificationDeliveryException("down", null)).when(notificationSender).sendAll(any());

		mvc.perform(role(idOf(hugo), "TENANT_VIEWER").with(user(gina))).andExpect(status().isNoContent());

		assertThat(users.findByExternalId(hugo).orElseThrow().getRoles()).containsExactly(Role.TENANT_VIEWER);
	}

	@Test
	void theLastTenantAdminKeepsTheRoleAndAnApplicationAdminKeepsAdmin() throws Exception {
		long organization = organization();
		String cleo = member("cleo-" + run, organization, Role.TENANT_ADMIN);
		String admin = member("dora-" + run, organization, Role.TENANT_USER, Role.ADMIN);
		long cleoId = idOf(cleo);
		long adminId = idOf(admin);

		mvc.perform(role(cleoId, "TENANT_USER").with(user(cleo))).andExpect(status().isConflict());
		mvc.perform(role(adminId, "ADMIN").with(user(cleo))).andExpect(status().isBadRequest());
		mvc.perform(role(adminId, "TENANT_VIEWER").with(user(admin))).andExpect(status().isForbidden());
		mvc.perform(role(adminId, "TENANT_ADMIN").with(user(cleo))).andExpect(status().isNoContent());
		// With a second tenant admin, Cleo may step down.
		mvc.perform(role(cleoId, "TENANT_USER").with(user(cleo))).andExpect(status().isNoContent());

		assertThat(users.findById(adminId).orElseThrow().getRoles()).containsExactlyInAnyOrder(Role.ADMIN,
				Role.TENANT_ADMIN);
		assertThat(users.findById(cleoId).orElseThrow().getRoles()).containsExactly(Role.TENANT_USER);
	}

	@Test
	void anotherOrganizationsUserIsNotFound() throws Exception {
		String eva = member("eva-" + run, organization(), Role.TENANT_ADMIN);
		String finn = member("finn-" + run, organization(), Role.TENANT_USER);

		mvc.perform(role(idOf(finn), "TENANT_VIEWER").with(user(eva))).andExpect(status().isNotFound());
		assertThat(users.findByExternalId(finn).orElseThrow().getRoles()).containsExactly(Role.TENANT_USER);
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

	private static MockHttpServletRequestBuilder role(long userId, String role) {
		return put("/api/tenant/users/" + userId + "/role").contentType(MediaType.APPLICATION_JSON)
				.content("{\"role\":\"" + role + "\"}");
	}

	private long organization() {
		return tenants.save(Tenant.builder().type(TenantType.ORGANIZATION).name("Org " + run + "-" + System.nanoTime())
				.build()).getId();
	}

	/** A user already in {@code organization}, as after accepting an invitation. */
	private String member(String subject, long organization, Role... roles) {
		users.save(User.builder().externalId(subject).tenantId(organization).roles(EnumSet.copyOf(List.of(roles)))
				.email(subject + "@example.com").displayName(subject).build());
		return subject;
	}

	private long idOf(String subject) {
		return users.findByExternalId(subject).orElseThrow().getId();
	}

	private static RequestPostProcessor user(String subject) {
		return jwt().jwt(token -> token.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true).claim("name", subject));
	}
}
