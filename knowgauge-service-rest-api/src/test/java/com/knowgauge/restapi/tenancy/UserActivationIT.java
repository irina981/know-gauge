package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.notification.AccessChangeMailer;
import com.knowgauge.core.port.notification.AccessChangeMailer.AccessChangeMail;
import com.knowgauge.core.port.notification.InvitationMailer;
import com.knowgauge.core.port.notification.TenantInvitationMailer;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;

/**
 * Deactivating and reactivating a user (KG-73), against real PostgreSQL; storage, mail and the identity provider are
 * mocked. Each test makes its own workspaces.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserActivationIT {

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

	private int run;

	@BeforeEach
	void setUp() {
		when(identity.isEnabled()).thenReturn(true);
		clearInvocations(identity);
		run++;
	}

	@Test
	void aTenantAdminDeactivatesAUserWhoIsRefusedAtOnceAndReactivatesThem() throws Exception {
		long organization = tenant(TenantType.ORGANIZATION);
		String ana = member("ana-" + run, organization, Role.TENANT_ADMIN);
		String ben = member("ben-" + run, organization, Role.TENANT_USER);
		long benId = idOf(ben);

		// Ben's token is in use (and his account cached) before he is deactivated.
		mvc.perform(get("/api/me").with(user(ben))).andExpect(status().isOk());
		mvc.perform(post("/api/tenant/users/" + benId + "/deactivate").with(user(ana)))
				.andExpect(status().isNoContent());

		verify(identity).setEnabled(ben, false);
		mvc.perform(get("/api/me").with(user(ben))).andExpect(status().isForbidden())
				.andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("deactivated")));
		mvc.perform(get("/api/tenant/users").with(user(ana))).andExpect(status().isOk())
				.andExpect(jsonPath("$[?(@.id == " + benId + ")].status").value("DEACTIVATED"));
		User deactivated = users.findById(benId).orElseThrow();
		assertThat(deactivated.getUpdatedBy()).isEqualTo(idOf(ana));

		mvc.perform(post("/api/tenant/users/" + benId + "/activate").with(user(ana)))
				.andExpect(status().isNoContent());
		verify(identity).setEnabled(ben, true);
		mvc.perform(get("/api/me").with(user(ben))).andExpect(status().isOk());
		assertThat(users.findById(benId).orElseThrow().isActive()).isTrue();
		assertThat(accessMails()).extracting(AccessChangeMail::to).containsOnly(ben + "@example.com");
		assertThat(accessMails()).extracting(AccessChangeMail::change).containsExactly(AccessChange.DEACTIVATED,
				AccessChange.REACTIVATED);
	}

	@Test
	void someUsersAreNotDeactivated() throws Exception {
		long organization = tenant(TenantType.ORGANIZATION);
		String cleo = member("cleo-" + run, organization, Role.TENANT_ADMIN);
		String dora = member("dora-" + run, organization, Role.TENANT_ADMIN, Role.ADMIN);
		String eli = member("eli-" + run, organization, Role.TENANT_USER);

		mvc.perform(post("/api/tenant/users/" + idOf(cleo) + "/deactivate").with(user(cleo)))
				.andExpect(status().isConflict());
		mvc.perform(post("/api/tenant/users/" + idOf(dora) + "/deactivate").with(user(cleo)))
				.andExpect(status().isConflict());
		mvc.perform(post("/api/tenant/users/" + idOf(cleo) + "/deactivate").with(user(eli)))
				.andExpect(status().isForbidden());
		verify(identity, never()).setEnabled(anyString(), anyBoolean());
	}

	@Test
	void aFailingIdentityProviderLeavesTheUserActive() throws Exception {
		long organization = tenant(TenantType.ORGANIZATION);
		String finn = member("finn-" + run, organization, Role.TENANT_ADMIN);
		String gil = member("gil-" + run, organization, Role.TENANT_USER);
		doThrow(new IdentityProviderException("down")).when(identity).setEnabled(gil, false);

		mvc.perform(post("/api/tenant/users/" + idOf(gil) + "/deactivate").with(user(finn)))
				.andExpect(status().isServiceUnavailable());

		assertThat(users.findByExternalId(gil).orElseThrow().isActive()).isTrue();
		assertThat(accessMails()).isEmpty();
		mvc.perform(get("/api/me").with(user(gil))).andExpect(status().isOk());
	}

	@Test
	void anApplicationAdminDeactivatesPersonalUsersOnly() throws Exception {
		// Signing in makes each a personal workspace; the admin's email is in kg.account.admin-emails.
		String admin = signIn(ADMIN);
		String hana = signIn("hana-" + run);
		String ivan = member("ivan-" + run, tenant(TenantType.ORGANIZATION), Role.TENANT_ADMIN);
		long hanaId = idOf(hana);

		mvc.perform(post("/api/admin/users/" + hanaId + "/deactivate").with(user(hana)))
				.andExpect(status().isForbidden());
		mvc.perform(post("/api/admin/users/" + hanaId + "/deactivate").with(user(admin)))
				.andExpect(status().isNoContent());
		verify(identity).setEnabled(hana, false);
		mvc.perform(get("/api/me").with(user(hana))).andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/users").param("status", "DEACTIVATED").param("search", "hana-" + run)
				.with(user(admin))).andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].userId").value(hanaId))
				.andExpect(jsonPath("$.content[0].status").value("DEACTIVATED"));

		mvc.perform(post("/api/admin/users/" + idOf(ivan) + "/deactivate").with(user(admin)))
				.andExpect(status().isConflict());
		mvc.perform(post("/api/admin/users/" + hanaId + "/activate").with(user(admin)))
				.andExpect(status().isNoContent());
		mvc.perform(get("/api/me").with(user(hana))).andExpect(status().isOk());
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

	private long idOf(String subject) {
		return users.findByExternalId(subject).orElseThrow().getId();
	}

	private static RequestPostProcessor user(String subject) {
		return jwt().jwt(token -> token.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true).claim("name", subject));
	}
}
