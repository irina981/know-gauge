package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.TenantInvitation;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.notification.AccessChangeMailer;
import com.knowgauge.core.port.notification.AccessChangeMailer.AccessChangeMail;
import com.knowgauge.core.port.notification.InvitationMailer;
import com.knowgauge.core.port.notification.TenantInvitationMailer;
import com.knowgauge.core.port.repository.TenantInvitationRepository;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.service.settings.TenantSettingsService;

/**
 * Granting and revoking the application admin role (KG-72), against real PostgreSQL; storage, mail and the identity
 * provider are mocked. Each test makes its own workspaces.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminRoleIT {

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
	private UserRepository users;
	@Autowired
	private TenantRepository tenants;
	@Autowired
	private TenantInvitationRepository invitations;
	@Autowired
	private TenantSettingsService settings;

	private int run;

	@BeforeEach
	void setUp() {
		run++;
	}

	@Test
	void grantingAndRevokingApplyAtOnce() throws Exception {
		String admin = signIn(ADMIN);
		String petra = signIn("petra-" + run);
		long petraId = idOf(petra);
		mvc.perform(get("/api/admin/users").with(user(petra))).andExpect(status().isForbidden());
		assertThat(settings.limits(tenantOf(petra)).questionsPerTest()).isNotNull();

		mvc.perform(put(role(petraId)).with(user(petra))).andExpect(status().isForbidden());
		mvc.perform(put(role(petraId)).with(user(admin))).andExpect(status().isNoContent());

		// With the same token and an account cached before the change.
		mvc.perform(get("/api/admin/users").with(user(petra))).andExpect(status().isOk());
		assertThat(rolesOf(petra)).containsExactlyInAnyOrder(Role.ADMIN, Role.TENANT_ADMIN);
		assertThat(settings.limits(tenantOf(petra)).questionsPerTest()).isNull();

		// The new admin can revoke neither the default admin nor themselves.
		mvc.perform(delete(role(idOf(admin))).with(user(petra))).andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("default")));
		mvc.perform(delete(role(petraId)).with(user(petra))).andExpect(status().isConflict());

		mvc.perform(delete(role(petraId)).with(user(admin))).andExpect(status().isNoContent());
		mvc.perform(get("/api/admin/users").with(user(petra))).andExpect(status().isForbidden());
		assertThat(rolesOf(petra)).containsExactly(Role.TENANT_ADMIN);
		assertThat(rolesOf(admin)).contains(Role.ADMIN);

		// KG-79: Petra is told of both, the refused calls of nothing.
		assertThat(accessMails()).extracting(AccessChangeMail::to).containsOnly(petra + "@example.com");
		assertThat(accessMails()).extracting(AccessChangeMail::change).containsExactly(AccessChange.ADMIN_GRANTED,
				AccessChange.ADMIN_REVOKED);
		assertThat(accessMails()).extracting(AccessChangeMail::changedBy).containsOnlyNulls();
	}

	@Test
	void anOrganizationsMemberIsNotMadeAnAdminButAnAdminInOneIsRevoked() throws Exception {
		String admin = signIn(ADMIN);
		long organization = tenant(TenantType.ORGANIZATION);
		String uma = member("uma-" + run, organization, Role.TENANT_USER);
		String olga = member("olga-" + run, organization, Role.TENANT_ADMIN, Role.ADMIN);

		mvc.perform(put(role(idOf(uma))).with(user(admin))).andExpect(status().isConflict());
		assertThat(rolesOf(uma)).containsExactly(Role.TENANT_USER);

		mvc.perform(delete(role(idOf(olga))).with(user(admin))).andExpect(status().isNoContent());
		assertThat(rolesOf(olga)).containsExactly(Role.TENANT_ADMIN);
		mvc.perform(put(role(999_999)).with(user(admin))).andExpect(status().isNotFound());
	}

	@Test
	void anAdminCannotAcceptAnOrganizationsInvitation() throws Exception {
		String admin = signIn(ADMIN);
		long before = tenantOf(admin);
		long organization = tenant(TenantType.ORGANIZATION);
		String token = "admin-role-it-" + System.nanoTime();
		invitations.save(TenantInvitation.builder().tenantId(organization).email(ADMIN + "@example.com")
				.role(Role.TENANT_USER).publicToken(token).build());

		mvc.perform(post("/api/me/tenant-invitations/" + token + "/accept").with(user(admin)))
				.andExpect(status().isConflict());

		assertThat(tenantOf(admin)).isEqualTo(before);
		assertThat(rolesOf(admin)).contains(Role.ADMIN);
	}

	/** Two admins revoking each other at the same moment: the lock lets one through, so an admin is left. */
	@Test
	void twoAdminsRevokingEachOtherLeaveOne() throws Exception {
		String vera = member("vera-" + run, tenant(TenantType.ORGANIZATION), Role.TENANT_ADMIN, Role.ADMIN);
		String wanda = member("wanda-" + run, tenant(TenantType.ORGANIZATION), Role.TENANT_ADMIN, Role.ADMIN);
		signIn(vera);
		signIn(wanda);
		long veraId = idOf(vera);
		long wandaId = idOf(wanda);

		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			CyclicBarrier start = new CyclicBarrier(2);
			Future<Integer> first = pool.submit(() -> {
				start.await();
				return mvc.perform(delete(role(wandaId)).with(user(vera))).andReturn().getResponse().getStatus();
			});
			Future<Integer> second = pool.submit(() -> {
				start.await();
				return mvc.perform(delete(role(veraId)).with(user(wanda))).andReturn().getResponse().getStatus();
			});
			assertThat(List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)))
					.containsExactlyInAnyOrder(204, 403);
		} finally {
			pool.shutdownNow();
		}
		assertThat(rolesOf(vera).contains(Role.ADMIN)).isNotEqualTo(rolesOf(wanda).contains(Role.ADMIN));
	}

	// ---------------- helpers ----------------

	/** The emails about changed access sent so far (KG-79). */
	private List<AccessChangeMail> accessMails() {
		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<AccessChangeMail>> mails = ArgumentCaptor.forClass(List.class);
		verify(accessMailer, atLeast(0)).send(mails.capture());
		return mails.getAllValues().stream().flatMap(List::stream).toList();
	}

	private long tenant(TenantType type) {
		return tenants.save(Tenant.builder().type(type).name(type + " " + run + "-" + System.nanoTime()).build())
				.getId();
	}

	/** A user already in {@code tenant}, as after accepting an invitation. */
	private String member(String subject, long tenant, Role... roles) {
		users.save(User.builder().externalId(subject).tenantId(tenant).roles(EnumSet.copyOf(List.of(roles)))
				.email(subject + "@example.com").displayName(subject).build());
		return subject;
	}

	private String signIn(String subject) throws Exception {
		mvc.perform(get("/api/me").with(user(subject))).andExpect(status().isOk());
		return subject;
	}

	private static String role(long userId) {
		return "/api/admin/users/" + userId + "/roles/ADMIN";
	}

	private Set<Role> rolesOf(String subject) {
		return users.findByExternalId(subject).orElseThrow().getRoles();
	}

	private long tenantOf(String subject) {
		return users.findByExternalId(subject).orElseThrow().getTenantId();
	}

	private long idOf(String subject) {
		return users.findByExternalId(subject).orElseThrow().getId();
	}

	private static RequestPostProcessor user(String subject) {
		return jwt().jwt(token -> token.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true).claim("name", subject));
	}
}
