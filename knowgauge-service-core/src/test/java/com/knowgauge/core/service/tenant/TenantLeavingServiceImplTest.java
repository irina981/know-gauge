package com.knowgauge.core.service.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.TenantLeavingConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;

/** A member leaves their organization, and their account goes with them (KG-77). */
class TenantLeavingServiceImplTest {

	private static final long TENANT = 7L;
	private static final long ANA = 70L;
	private static final long BOB = 71L;

	private final TenantRepository tenants = mock(TenantRepository.class);
	private final UserRepository users = mock(UserRepository.class);
	private final IdentityProvider identity = mock(IdentityProvider.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final TenantLeavingTransactionalServiceImpl transactional = mock(TenantLeavingTransactionalServiceImpl.class);
	private final List<User> members = new ArrayList<>();

	private TenantLeavingService signedInAs(long userId) {
		when(context.userId()).thenReturn(OptionalLong.of(userId));
		Set<Role> roles = members.stream().filter(u -> u.getId() == userId).findFirst().orElseThrow().getRoles();
		return new TenantLeavingServiceImpl(users, tenants, identity, () -> Optional.of(roles), context, transactional);
	}

	private void workspace(TenantType type) {
		when(identity.isEnabled()).thenReturn(true);
		when(tenants.findById(TENANT))
				.thenReturn(Optional.of(Tenant.builder().id(TENANT).type(type).name("Acme").build()));
		when(users.findByTenantId(TENANT)).thenReturn(members);
	}

	private void member(long id, Role... roles) {
		User user = User.builder().id(id).tenantId(TENANT).externalId("subject-" + id).roles(Set.of(roles)).build();
		members.add(user);
		when(users.findById(id)).thenReturn(Optional.of(user));
	}

	@Test
	void aMemberLeavesTheSignInGoesFirstThenTheRow() {
		member(ANA, Role.TENANT_ADMIN);
		member(BOB, Role.TENANT_USER);
		workspace(TenantType.ORGANIZATION);

		TenantLeavingService.LeftTenant left = signedInAs(BOB).leave();

		assertThat(left).isEqualTo(new TenantLeavingService.LeftTenant(TENANT, BOB, "subject-71"));
		InOrder order = inOrder(identity, transactional);
		order.verify(identity).deleteUser("subject-71");
		order.verify(transactional).deleteUser(BOB);
	}

	@Test
	void aViewerMayLeaveToo() {
		member(ANA, Role.TENANT_ADMIN);
		member(BOB, Role.TENANT_VIEWER);
		workspace(TenantType.ORGANIZATION);

		signedInAs(BOB).leave();

		verify(transactional).deleteUser(BOB);
	}

	@Test
	void aTenantAdminLeavesWhenAnotherAdminStays() {
		member(ANA, Role.TENANT_ADMIN);
		member(BOB, Role.TENANT_ADMIN);
		workspace(TenantType.ORGANIZATION);

		signedInAs(ANA).leave();

		verify(transactional).deleteUser(ANA);
	}

	@Test
	void theLastTenantAdminCannotLeave() {
		member(ANA, Role.TENANT_ADMIN);
		member(BOB, Role.TENANT_USER);
		workspace(TenantType.ORGANIZATION);

		assertThatThrownBy(() -> signedInAs(ANA).leave()).isInstanceOf(TenantLeavingConflictException.class)
				.hasMessageContaining("last admin");
		verify(identity, never()).deleteUser(anyString());
		verify(transactional, never()).deleteUser(anyLong());
	}

	@Test
	void aPersonalWorkspaceCannotBeLeft() {
		member(ANA, Role.TENANT_ADMIN);
		workspace(TenantType.PERSONAL);

		assertThatThrownBy(() -> signedInAs(ANA).leave()).isInstanceOf(TenantLeavingConflictException.class);
		verify(transactional, never()).deleteUser(anyLong());
	}

	@Test
	void anApplicationAdminCannotLeave() {
		member(ANA, Role.TENANT_ADMIN);
		member(BOB, Role.TENANT_ADMIN, Role.ADMIN);
		workspace(TenantType.ORGANIZATION);

		assertThatThrownBy(() -> signedInAs(BOB).leave()).isInstanceOf(TenantLeavingConflictException.class);
		verify(transactional, never()).deleteUser(anyLong());
	}

	@Test
	void nobodySignedInCannotLeave() {
		TenantLeavingService service = new TenantLeavingServiceImpl(users, tenants, identity, Optional::empty, context,
				transactional);
		when(context.userId()).thenReturn(OptionalLong.of(ANA));

		assertThatThrownBy(service::leave).isInstanceOf(PermissionDeniedException.class);
		verify(transactional, never()).deleteUser(anyLong());
	}

	@Test
	void aFailingSignInServiceKeepsTheAccount() {
		member(ANA, Role.TENANT_ADMIN);
		member(BOB, Role.TENANT_USER);
		workspace(TenantType.ORGANIZATION);
		doThrow(new IdentityProviderException("down")).when(identity).deleteUser(any());

		assertThatThrownBy(() -> signedInAs(BOB).leave()).isInstanceOf(IdentityProviderException.class);
		verify(transactional, never()).deleteUser(anyLong());
	}
}
