package com.knowgauge.core.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.TenantInvitation;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.repository.TenantInvitationRepository;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.service.tenant.TenantJoiner;
import com.knowgauge.core.service.tenant.TenantWriter;

class AccountServiceImplTest {

	private static final String SUBJECT = "6f1c2a3b-4d5e-4f60-8a71-b2c3d4e5f601";

	private UserRepository userRepository;
	private TenantRepository tenantRepository;
	private AccountProperties properties;
	private TenantSettingsService tenantSettings;
	private TenantInvitationRepository invitationRepository;
	private ExecutionContext executionContext;
	private AccountServiceImpl service;
	private final AtomicLong ids = new AtomicLong(10);

	@BeforeEach
	void setUp() {
		userRepository = mock(UserRepository.class);
		tenantRepository = mock(TenantRepository.class);
		tenantSettings = mock(TenantSettingsService.class);
		when(userRepository.findByExternalId(any())).thenReturn(Optional.empty());
		when(userRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0, User.class)));
		when(tenantRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0, Tenant.class)));
		properties = new AccountProperties();
		properties.setAdminEmails(List.of("Admin@Example.com"));
		// Runs the task like the real context; the tests check it is used for every sign-in write.
		executionContext = mock(ExecutionContext.class);
		when(executionContext.callAsSystemWithoutTenant(any()))
				.thenAnswer(inv -> inv.getArgument(0, Supplier.class).get());
		invitationRepository = mock(TenantInvitationRepository.class);
		when(invitationRepository.findOldestPendingByEmail(any())).thenReturn(Optional.empty());
		service = new AccountServiceImpl(new AccountTransactionalServiceImpl(userRepository, tenantRepository,
				properties, tenantSettings, invitationRepository,
				new TenantJoiner(new UserWriter(userRepository), tenantRepository, invitationRepository),
				new UserWriter(userRepository), new TenantWriter(tenantRepository)), executionContext);
	}

	@Test
	void firstSignInWithAPendingInvitationJoinsThatTenantInsteadOfANewOne() {
		Tenant organization = Tenant.builder().id(500L).type(TenantType.ORGANIZATION).name("Acme").build();
		TenantInvitation invitation = TenantInvitation.builder().id(7L).tenantId(500L).email("ana@example.com")
				.role(Role.TENANT_ADMIN).publicToken("t").build();
		when(invitationRepository.findOldestPendingByEmail("ana@example.com")).thenReturn(Optional.of(invitation));
		when(tenantRepository.findById(500L)).thenReturn(Optional.of(organization));

		User user = service.signIn(SUBJECT, "Ana@Example.com", true, "Ana");

		assertThat(user.getTenantId()).isEqualTo(500L);
		assertThat(user.getRoles()).containsExactly(Role.TENANT_ADMIN);
		assertThat(invitation.getAcceptedUserId()).isEqualTo(user.getId());
		assertThat(invitation.getAcceptedAt()).isNotNull();
		verify(invitationRepository).save(invitation);
		// No personal tenant, and the organization's owner stays empty.
		verify(tenantRepository, never()).save(any());
	}

	@Test
	void firstSignInJoiningAPersonalTenantMakesTheUserItsOwner() {
		Tenant personal = Tenant.builder().id(501L).type(TenantType.PERSONAL).name("Ana's").build();
		when(invitationRepository.findOldestPendingByEmail("ana@example.com")).thenReturn(Optional.of(TenantInvitation
				.builder().id(8L).tenantId(501L).email("ana@example.com").role(Role.TENANT_ADMIN).publicToken("t").build()));
		when(tenantRepository.findById(501L)).thenReturn(Optional.of(personal));

		User user = service.signIn(SUBJECT, "ana@example.com", true, "Ana");

		assertThat(user.getTenantId()).isEqualTo(501L);
		assertThat(personal.getOwnerUserId()).isEqualTo(user.getId());
	}

	@Test
	void anUnverifiedEmailNeverJoinsAnInvitedTenant() {
		User user = service.signIn(SUBJECT, "ana@example.com", false, "Ana");

		verify(invitationRepository, never()).findOldestPendingByEmail(any());
		assertThat(lastSavedTenant().getType()).isEqualTo(TenantType.PERSONAL);
		assertThat(lastSavedTenant().getId()).isEqualTo(user.getTenantId());
	}

	@Test
	void firstSignInCreatesThePersonalTenantAndTheUserAsItsTenantAdmin() {
		User user = service.signIn(SUBJECT, "ana@example.com", true, "  Ana   Petrovic ");

		assertThat(user.getId()).isNotNull();
		assertThat(user.getExternalId()).isEqualTo(SUBJECT);
		assertThat(user.getRoles()).containsExactly(Role.TENANT_ADMIN);
		assertThat(user.getDisplayName()).isEqualTo("Ana Petrovic");
		assertThat(user.getLastSeenAt()).isNotNull();
		// saved twice: created, then linked to its owner
		verify(tenantRepository, times(2)).save(any());
		Tenant tenant = lastSavedTenant();
		assertThat(tenant.getId()).isEqualTo(user.getTenantId());
		assertThat(tenant.getType()).isEqualTo(TenantType.PERSONAL);
		assertThat(tenant.getName()).isEqualTo("Ana Petrovic");
		assertThat(tenant.getOwnerUserId()).isEqualTo(user.getId());
	}

	@Test
	void signInWritesAsTheSystemUser() {
		service.signIn(SUBJECT, "ana@example.com", true, "Ana");

		// Nobody is signed in yet: created_by / updated_by of the user and the tenant are the system user (0).
		verify(executionContext).callAsSystemWithoutTenant(any());
	}

	@Test
	void tenantIsNamedAfterTheEmailWhenTheTokenHasNoName() {
		service.signIn(SUBJECT, "ana@example.com", true, null);

		assertThat(lastSavedTenant().getName()).isEqualTo("ana@example.com");
	}

	@Test
	void laterSignInKeepsTheTenantAndTakesTheNewEmail() {
		User existing = User.builder().id(5L).externalId(SUBJECT).tenantId(7L).roles(EnumSet.of(Role.TENANT_ADMIN))
				.email("old@example.com").displayName("Ana").build();
		when(userRepository.findByExternalId(SUBJECT)).thenReturn(Optional.of(existing));

		User user = service.signIn(SUBJECT, "new@example.com", true, "Ana");

		assertThat(user.getTenantId()).isEqualTo(7L);
		assertThat(user.getEmail()).isEqualTo("new@example.com");
		verify(tenantRepository, never()).save(any());
	}

	@Test
	void concurrentFirstSignInReadsTheUserTheOtherRequestCreated() {
		User created = User.builder().id(5L).externalId(SUBJECT).tenantId(7L).roles(EnumSet.of(Role.TENANT_ADMIN)).build();
		when(userRepository.findByExternalId(SUBJECT)).thenReturn(Optional.empty(), Optional.of(created));
		org.mockito.Mockito.doThrow(new DataIntegrityViolationException("uk_users_external_id"))
				.doAnswer(inv -> inv.getArgument(0)).when(userRepository).save(any());

		User user = service.signIn(SUBJECT, null, false, null);

		assertThat(user.getId()).isEqualTo(5L);
		assertThat(user.getTenantId()).isEqualTo(7L);
	}

	@Test
	void rejectsAMissingOrReservedSubject() {
		assertThatThrownBy(() -> service.signIn(" ", null, false, null)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> service.signIn("system", null, false, null)).isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("reserved");
		verify(userRepository, never()).save(any());
	}

	@Test
	void aListedVerifiedEmailIsAlsoAdminFromTheFirstSignIn() {
		User user = service.signIn(SUBJECT, "admin@example.com", true, "Admin");

		assertThat(user.getRoles()).containsExactlyInAnyOrder(Role.ADMIN, Role.TENANT_ADMIN);
		// An admin's own tenant has no limits (ADR014).
		verify(tenantSettings).setUnlimited(user.getTenantId());
	}

	@Test
	void aListedEmailInvitedToAnOrganizationGetsAPersonalTenantAndIsAdmin() {
		TenantInvitation invitation = TenantInvitation.builder().id(7L).tenantId(500L).email("admin@example.com")
				.role(Role.TENANT_USER).publicToken("t").build();
		when(invitationRepository.findOldestPendingByEmail("admin@example.com")).thenReturn(Optional.of(invitation));
		when(tenantRepository.findById(500L))
				.thenReturn(Optional.of(Tenant.builder().id(500L).type(TenantType.ORGANIZATION).name("Acme").build()));

		User user = service.signIn(SUBJECT, "admin@example.com", true, "Admin");

		assertThat(user.getRoles()).containsExactlyInAnyOrder(Role.ADMIN, Role.TENANT_ADMIN);
		assertThat(lastSavedTenant().getType()).isEqualTo(TenantType.PERSONAL);
		assertThat(user.getTenantId()).isEqualTo(lastSavedTenant().getId());
		assertThat(invitation.getAcceptedAt()).isNull();
	}

	@Test
	void anOrganizationsMemberIsNotMadeAdminWhenTheirEmailIsListed() {
		User existing = User.builder().id(5L).externalId(SUBJECT).tenantId(500L).roles(EnumSet.of(Role.TENANT_USER))
				.email("admin@example.com").build();
		when(userRepository.findByExternalId(SUBJECT)).thenReturn(Optional.of(existing));
		when(tenantRepository.findById(500L))
				.thenReturn(Optional.of(Tenant.builder().id(500L).type(TenantType.ORGANIZATION).name("Acme").build()));

		User user = service.signIn(SUBJECT, "admin@example.com", true, null);

		assertThat(user.getRoles()).containsExactly(Role.TENANT_USER);
		// Before KG-72 the whole organization got no limits here.
		verify(tenantSettings, never()).setUnlimited(any());
	}

	@Test
	void anExistingUserBecomesAdminWhenTheirEmailIsListed() {
		when(tenantRepository.findById(7L))
				.thenReturn(Optional.of(Tenant.builder().id(7L).type(TenantType.PERSONAL).name("Admin").build()));
		User existing = User.builder().id(5L).externalId(SUBJECT).tenantId(7L).roles(EnumSet.of(Role.TENANT_ADMIN))
				.email("admin@example.com").build();
		when(userRepository.findByExternalId(SUBJECT)).thenReturn(Optional.of(existing));

		User user = service.signIn(SUBJECT, "admin@example.com", true, null);

		assertThat(user.getRoles()).containsExactlyInAnyOrder(Role.ADMIN, Role.TENANT_ADMIN);
		verify(tenantSettings).setUnlimited(7L);
	}

	@Test
	void anExistingAdminKeepsTheLimitsTheirTenantHasNow() {
		User existing = User.builder().id(5L).externalId(SUBJECT).tenantId(7L)
				.roles(EnumSet.of(Role.TENANT_ADMIN, Role.ADMIN)).email("admin@example.com").build();
		when(userRepository.findByExternalId(SUBJECT)).thenReturn(Optional.of(existing));

		service.signIn(SUBJECT, "admin@example.com", true, null);

		verify(tenantSettings, never()).setUnlimited(any());
	}

	@Test
	void anUnverifiedOrUnlistedEmailNeverMakesAnAdmin() {
		assertThat(service.signIn(SUBJECT, "admin@example.com", false, null).getRoles())
				.containsExactly(Role.TENANT_ADMIN);
		assertThat(service.signIn("other-subject", "ana@example.com", true, null).getRoles())
				.containsExactly(Role.TENANT_ADMIN);
		verify(tenantSettings, never()).setUnlimited(any());
	}

	private Tenant lastSavedTenant() {
		org.mockito.ArgumentCaptor<Tenant> captor = org.mockito.ArgumentCaptor.forClass(Tenant.class);
		verify(tenantRepository, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
		return captor.getValue();
	}

	private <T extends com.knowgauge.core.model.PersistedObject> T withId(T object) {
		if (object.getId() == null) {
			object.setId(ids.incrementAndGet());
		}
		return object;
	}
}
