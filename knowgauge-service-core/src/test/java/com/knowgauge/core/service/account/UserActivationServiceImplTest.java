package com.knowgauge.core.service.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.context.TenantViewProvider;
import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.TenantAccessDeniedException;
import com.knowgauge.core.exception.UserActivationConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.model.enums.UserStatus;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;

/** Deactivating and reactivating a user (KG-73), by a tenant admin or, for a personal user, an application admin. */
class UserActivationServiceImplTest {

	private static final long ORG = 7L;
	private static final long PERSONAL = 8L;
	private static final long ANA = 70L;
	private static final long BOB = 71L;
	private static final long CARL = 72L;

	private final TenantRepository tenants = mock(TenantRepository.class);
	private final UserRepository users = mock(UserRepository.class);
	private final IdentityProvider identity = mock(IdentityProvider.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final TenantViewProvider tenantView = mock(TenantViewProvider.class);
	private final UserActivationTransactionalServiceImpl transactional = mock(
			UserActivationTransactionalServiceImpl.class);
	private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
	private final List<User> members = new ArrayList<>();

	@BeforeEach
	void setUp() {
		when(identity.isEnabled()).thenReturn(true);
		when(context.tenantId()).thenReturn(ORG);
		when(users.findByTenantId(ORG)).thenReturn(members);
		when(transactional.deactivate(any(), anyLong())).thenReturn(true);
		when(transactional.activate(any(), anyLong())).thenReturn(true);
		tenant(ORG, TenantType.ORGANIZATION);
		tenant(PERSONAL, TenantType.PERSONAL);
	}

	private void tenant(long id, TenantType type) {
		when(tenants.findById(id)).thenReturn(Optional.of(Tenant.builder().id(id).type(type).name("T" + id).build()));
	}

	private User user(long id, long tenant, Role... roles) {
		User user = User.builder().id(id).tenantId(tenant).externalId("subject-" + id)
				.roles(EnumSet.copyOf(List.of(roles))).build();
		if (tenant == ORG) {
			members.add(user);
		}
		when(users.findById(id)).thenReturn(Optional.of(user));
		return user;
	}

	private UserActivationService signedInAs(long userId, Role... roles) {
		when(context.userId()).thenReturn(OptionalLong.of(userId));
		Optional<Set<Role>> current = Optional.of(EnumSet.copyOf(List.of(roles)));
		return new UserActivationServiceImpl(users, tenants, identity, () -> current, context, tenantView,
				transactional, events);
	}

	@Test
	void aTenantAdminDeactivatesAUserMarkedFirstThenDisabled() {
		User ana = user(ANA, ORG, Role.TENANT_ADMIN);
		User bob = user(BOB, ORG, Role.TENANT_USER);

		assertThat(signedInAs(ANA, Role.TENANT_ADMIN).deactivateInOwnTenant(BOB).userSubject()).isEqualTo("subject-71");

		InOrder order = inOrder(transactional, identity, events);
		order.verify(transactional).deactivate(bob, ANA);
		order.verify(identity).setEnabled("subject-71", false);
		order.verify(events).publishEvent(new AccessChangedEvent(AccessChange.DEACTIVATED, List.of(bob),
				tenants.findById(ORG).orElseThrow(), null, ana));
	}

	@Test
	void aFailedDisableTakesTheMarkBack() {
		user(ANA, ORG, Role.TENANT_ADMIN);
		user(BOB, ORG, Role.TENANT_USER);
		doThrow(new IdentityProviderException("down")).when(identity).setEnabled("subject-71", false);

		assertThatThrownBy(() -> signedInAs(ANA, Role.TENANT_ADMIN).deactivateInOwnTenant(BOB))
				.isInstanceOf(IdentityProviderException.class);
		verify(transactional).activate(argThat(u -> u.getId() == BOB), eq(ANA));
	}

	@Test
	void reactivatingEnablesTheSignInFirst() {
		user(ANA, ORG, Role.TENANT_ADMIN);
		user(BOB, ORG, Role.TENANT_USER).setStatus(UserStatus.DEACTIVATED);

		signedInAs(ANA, Role.TENANT_ADMIN).activateInOwnTenant(BOB);

		InOrder order = inOrder(identity, transactional);
		order.verify(identity).setEnabled("subject-71", true);
		order.verify(transactional).activate(argThat(u -> u.getId() == BOB), eq(ANA));
	}

	@Test
	void aFailedEnableLeavesTheUserDeactivated() {
		user(ANA, ORG, Role.TENANT_ADMIN);
		user(BOB, ORG, Role.TENANT_USER).setStatus(UserStatus.DEACTIVATED);
		doThrow(new IdentityProviderException("down")).when(identity).setEnabled("subject-71", true);

		assertThatThrownBy(() -> signedInAs(ANA, Role.TENANT_ADMIN).activateInOwnTenant(BOB))
				.isInstanceOf(IdentityProviderException.class);
		verify(transactional, never()).activate(any(), anyLong());
	}

	@Test
	void anUnchangedStateCallsNothing() {
		user(ANA, ORG, Role.TENANT_ADMIN);
		user(BOB, ORG, Role.TENANT_USER).setStatus(UserStatus.DEACTIVATED);
		user(CARL, ORG, Role.TENANT_USER);
		UserActivationService service = signedInAs(ANA, Role.TENANT_ADMIN);

		service.deactivateInOwnTenant(BOB);
		service.activateInOwnTenant(CARL);

		verify(identity, never()).setEnabled(anyString(), anyBoolean());
	}

	@Test
	void neverYourselfAnApplicationAdminOrTheLastActiveTenantAdmin() {
		user(ANA, ORG, Role.TENANT_ADMIN);
		user(BOB, ORG, Role.TENANT_ADMIN, Role.ADMIN);
		user(CARL, ORG, Role.TENANT_ADMIN).setStatus(UserStatus.DEACTIVATED);
		UserActivationService service = signedInAs(BOB, Role.TENANT_ADMIN, Role.ADMIN);

		assertThatThrownBy(() -> service.deactivateInOwnTenant(BOB))
				.isInstanceOf(UserActivationConflictException.class).hasMessageContaining("yourself");
		assertThatThrownBy(() -> signedInAs(ANA, Role.TENANT_ADMIN).deactivateInOwnTenant(BOB))
				.isInstanceOf(UserActivationConflictException.class).hasMessageContaining("application admin");

		// Bob is an admin too, but Carl, the only other tenant admin besides Ana, is deactivated.
		members.remove(1);
		assertThatThrownBy(() -> signedInAs(BOB, Role.TENANT_ADMIN, Role.ADMIN).deactivateInOwnTenant(ANA))
				.isInstanceOf(UserActivationConflictException.class).hasMessageContaining("last active admin");
		verify(transactional, never()).deactivate(any(), anyLong());
	}

	@Test
	void onlyATenantAdminOfTheirOwnOrganization() {
		user(ANA, ORG, Role.TENANT_ADMIN);
		user(BOB, ORG, Role.TENANT_USER);
		user(CARL, PERSONAL, Role.TENANT_ADMIN);

		assertThatThrownBy(() -> signedInAs(BOB, Role.TENANT_USER).deactivateInOwnTenant(ANA))
				.isInstanceOf(PermissionDeniedException.class);
		assertThatThrownBy(() -> signedInAs(ANA, Role.TENANT_ADMIN).deactivateInOwnTenant(CARL))
				.isInstanceOf(ResourceNotFoundException.class);
		when(tenantView.isViewingOtherTenant()).thenReturn(true);
		assertThatThrownBy(() -> signedInAs(ANA, Role.TENANT_ADMIN).deactivateInOwnTenant(BOB))
				.isInstanceOf(TenantAccessDeniedException.class);
	}

	@Test
	void anApplicationAdminDeactivatesOnlyPersonalUsers() {
		user(ANA, PERSONAL, Role.TENANT_ADMIN, Role.ADMIN);
		user(BOB, ORG, Role.TENANT_USER);
		when(users.findById(CARL)).thenReturn(Optional.of(User.builder().id(CARL).tenantId(PERSONAL)
				.externalId("subject-72").roles(EnumSet.of(Role.TENANT_ADMIN)).build()));
		UserActivationService service = signedInAs(ANA, Role.TENANT_ADMIN, Role.ADMIN);

		service.deactivatePersonal(CARL);
		verify(transactional).deactivate(argThat(u -> u.getId() == CARL), eq(ANA));
		verify(identity).setEnabled("subject-72", false);

		assertThatThrownBy(() -> service.deactivatePersonal(BOB)).isInstanceOf(UserActivationConflictException.class);
		assertThatThrownBy(() -> service.deactivatePersonal(ANA)).isInstanceOf(UserActivationConflictException.class);
		assertThatThrownBy(() -> signedInAs(BOB, Role.TENANT_USER).deactivatePersonal(CARL))
				.isInstanceOf(PermissionDeniedException.class);
	}
}
