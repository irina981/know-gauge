package com.knowgauge.core.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.AdminRoleConflictException;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.model.enums.UserStatus;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.settings.TenantSettingsService;

/** Granting and revoking the application admin role (KG-72). */
class AdminRoleServiceImplTest {

	private static final long ORG = 7L;
	private static final long PERSONAL = 8L;
	private static final long ANA = 70L;
	private static final long BOB = 71L;

	private final UserRepository users = mock(UserRepository.class);
	private final TenantRepository tenants = mock(TenantRepository.class);
	private final TenantSettingsService settings = mock(TenantSettingsService.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final AccountProperties properties = new AccountProperties();
	private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);

	@BeforeEach
	void setUp() {
		properties.setAdminEmails(List.of("Default@Example.com"));
		when(tenants.findById(ORG))
				.thenReturn(Optional.of(Tenant.builder().id(ORG).type(TenantType.ORGANIZATION).build()));
		when(tenants.findById(PERSONAL))
				.thenReturn(Optional.of(Tenant.builder().id(PERSONAL).type(TenantType.PERSONAL).build()));
		when(users.lockAdminIds()).thenReturn(List.of(ANA, BOB));
	}

	private User user(long id, long tenant, Role... roles) {
		User user = User.builder().id(id).tenantId(tenant).externalId("subject-" + id).email(id + "@example.com")
				.roles(EnumSet.copyOf(List.of(roles))).build();
		when(users.findById(id)).thenReturn(Optional.of(user));
		return user;
	}

	private AdminRoleService signedInAs(long userId, Role... roles) {
		when(context.userId()).thenReturn(OptionalLong.of(userId));
		Optional<Set<Role>> current = Optional.of(EnumSet.copyOf(List.of(roles)));
		return new AdminRoleServiceImpl(users, tenants, new UserWriter(users), properties, settings, () -> current, context, events);
	}

	private AdminRoleService asAna() {
		return signedInAs(ANA, Role.TENANT_ADMIN, Role.ADMIN);
	}

	@Test
	void aPersonalUserBecomesAnAdminWithoutLimits() {
		User bob = user(BOB, PERSONAL, Role.TENANT_ADMIN);

		assertThat(asAna().grant(BOB).userSubject()).isEqualTo("subject-71");

		assertThat(bob.getRoles()).containsExactlyInAnyOrder(Role.ADMIN, Role.TENANT_ADMIN);
		verify(users).save(bob);
		verify(settings).setUnlimited(PERSONAL);
		verify(events).publishEvent(
				new AccessChangedEvent(AccessChange.ADMIN_GRANTED, List.of(bob), null, null, null));
	}

	@Test
	void anOrganizationsMemberOrADeactivatedUserIsNotMadeAnAdmin() {
		user(BOB, ORG, Role.TENANT_ADMIN);
		assertThatThrownBy(() -> asAna().grant(BOB)).isInstanceOf(AdminRoleConflictException.class)
				.hasMessageContaining("personal workspace");

		user(BOB, PERSONAL, Role.TENANT_ADMIN).setStatus(UserStatus.DEACTIVATED);
		assertThatThrownBy(() -> asAna().grant(BOB)).isInstanceOf(AdminRoleConflictException.class)
				.hasMessageContaining("deactivated");

		verify(users, never()).save(any());
		verify(settings, never()).setUnlimited(any());
	}

	@Test
	void anUnchangedRoleSavesNothing() {
		user(BOB, PERSONAL, Role.TENANT_ADMIN, Role.ADMIN);
		asAna().grant(BOB);
		user(BOB, PERSONAL, Role.TENANT_ADMIN);
		asAna().revoke(BOB);

		verify(users, never()).save(any());
		// An admin's workspace keeps the limits an admin may have given it since.
		verify(settings, never()).setUnlimited(any());
		verify(events, never()).publishEvent(any(Object.class));
	}

	@Test
	void revokingKeepsTheWorkspaceRoleAlsoInAnOrganization() {
		User bob = user(BOB, ORG, Role.TENANT_USER, Role.ADMIN);

		assertThat(asAna().revoke(BOB).userSubject()).isEqualTo("subject-71");

		assertThat(bob.getRoles()).containsExactly(Role.TENANT_USER);
		verify(users).save(bob);
	}

	@Test
	void theDefaultAdminIsNeverRevoked() {
		for (long tenant : new long[] { PERSONAL, ORG }) {
			user(BOB, tenant, Role.TENANT_ADMIN, Role.ADMIN).setEmail("default@example.com");
			assertThatThrownBy(() -> asAna().revoke(BOB)).isInstanceOf(AdminRoleConflictException.class)
					.hasMessageContaining("default");
		}
		verify(users, never()).save(any());
	}

	@Test
	void neverYourself() {
		user(ANA, PERSONAL, Role.TENANT_ADMIN, Role.ADMIN);

		assertThatThrownBy(() -> asAna().revoke(ANA)).isInstanceOf(AdminRoleConflictException.class)
				.hasMessageContaining("your own");
		verify(users, never()).save(any());
	}

	@Test
	void onlyWhoIsAnAdminNow() {
		user(BOB, PERSONAL, Role.TENANT_ADMIN, Role.ADMIN);

		assertThatThrownBy(() -> signedInAs(ANA, Role.TENANT_ADMIN).revoke(BOB))
				.isInstanceOf(PermissionDeniedException.class);
		// Revoked by Bob a moment ago: the request still carries the role, the database does not.
		when(users.lockAdminIds()).thenReturn(List.of(BOB));
		assertThatThrownBy(() -> asAna().revoke(BOB)).isInstanceOf(PermissionDeniedException.class);
		assertThatThrownBy(() -> asAna().grant(BOB)).isInstanceOf(PermissionDeniedException.class);
		verify(users, never()).save(any());
	}

	@Test
	void anUnknownUserIsNotFound() {
		when(users.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> asAna().grant(99L)).isInstanceOf(ResourceNotFoundException.class);
		assertThatThrownBy(() -> asAna().revoke(99L)).isInstanceOf(ResourceNotFoundException.class);
	}
}
