package com.knowgauge.core.service.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
import org.springframework.context.ApplicationEventPublisher;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.context.TenantViewProvider;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.TenantAccessDeniedException;
import com.knowgauge.core.exception.TenantRoleChangeConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.account.AccessChangedEvent;
import com.knowgauge.core.service.account.UserWriter;

/** A tenant admin changes the role of a user of their own organization (KG-75). */
class TenantMemberRoleServiceImplTest {

	private static final long TENANT = 7L;
	private static final long OTHER_TENANT = 8L;
	private static final long ANA = 70L;
	private static final long BOB = 71L;

	private final TenantRepository tenants = mock(TenantRepository.class);
	private final UserRepository users = mock(UserRepository.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final TenantViewProvider tenantView = mock(TenantViewProvider.class);
	private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
	private final List<User> members = new ArrayList<>();

	@BeforeEach
	void setUp() {
		when(context.tenantId()).thenReturn(TENANT);
		when(users.findByTenantId(TENANT)).thenReturn(members);
		when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));
		workspace(TenantType.ORGANIZATION);
	}

	private TenantMemberRoleService signedInAs(long userId) {
		when(context.userId()).thenReturn(OptionalLong.of(userId));
		Set<Role> roles = members.stream().filter(u -> u.getId() == userId).findFirst().orElseThrow().getRoles();
		return service(Optional.of(roles));
	}

	private TenantMemberRoleService service(Optional<Set<Role>> roles) {
		return new TenantMemberRoleServiceImpl(users, tenants, new UserWriter(users), () -> roles, context, tenantView, events);
	}

	private void workspace(TenantType type) {
		when(tenants.findById(TENANT))
				.thenReturn(Optional.of(Tenant.builder().id(TENANT).type(type).name("Acme").build()));
	}

	private User member(long id, long tenant, Role... roles) {
		User user = User.builder().id(id).tenantId(tenant).externalId("subject-" + id)
				.roles(EnumSet.copyOf(List.of(roles))).build();
		if (tenant == TENANT) {
			members.add(user);
		}
		when(users.findById(id)).thenReturn(Optional.of(user));
		return user;
	}

	@Test
	void aTenantAdminMakesAUserAViewer() {
		User ana = member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, TENANT, Role.TENANT_USER);

		User changed = signedInAs(ANA).changeRole(BOB, Role.TENANT_VIEWER);

		assertThat(changed.getRoles()).containsExactly(Role.TENANT_VIEWER);
		verify(users).save(changed);
		verify(events).publishEvent(new AccessChangedEvent(AccessChange.ROLE_CHANGED, List.of(changed),
				tenants.findById(TENANT).orElseThrow(), Role.TENANT_VIEWER, ana));
	}

	@Test
	void anApplicationAdminKeepsTheAdminRole() {
		member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, TENANT, Role.TENANT_ADMIN, Role.ADMIN);

		User changed = signedInAs(ANA).changeRole(BOB, Role.TENANT_USER);

		assertThat(changed.getRoles()).containsExactlyInAnyOrder(Role.ADMIN, Role.TENANT_USER);
	}

	@Test
	void aTenantAdminStepsDownWhileAnotherIsLeft() {
		member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, TENANT, Role.TENANT_ADMIN);

		assertThat(signedInAs(ANA).changeRole(ANA, Role.TENANT_USER).getRoles()).containsExactly(Role.TENANT_USER);
	}

	@Test
	void theLastTenantAdminKeepsTheRole() {
		member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, TENANT, Role.TENANT_USER);

		assertThatThrownBy(() -> signedInAs(ANA).changeRole(ANA, Role.TENANT_VIEWER))
				.isInstanceOf(TenantRoleChangeConflictException.class).hasMessageContaining("last admin");
		verify(users, never()).save(any());
	}

	@Test
	void theSameRoleChangesNothing() {
		member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, TENANT, Role.TENANT_USER);

		signedInAs(ANA).changeRole(BOB, Role.TENANT_USER);

		verify(users, never()).save(any());
	}

	@Test
	void onlyWorkspaceRolesAreGiven() {
		member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, TENANT, Role.TENANT_USER);
		TenantMemberRoleService service = signedInAs(ANA);

		assertThatThrownBy(() -> service.changeRole(BOB, Role.ADMIN)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> service.changeRole(BOB, null)).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void anotherWorkspacesUserIsNotFound() {
		member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, OTHER_TENANT, Role.TENANT_USER);

		assertThatThrownBy(() -> signedInAs(ANA).changeRole(BOB, Role.TENANT_VIEWER))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void onlyATenantAdminOfTheirOwnOrganizationChangesRoles() {
		member(ANA, TENANT, Role.TENANT_ADMIN);
		member(BOB, TENANT, Role.TENANT_USER);

		assertThatThrownBy(() -> signedInAs(BOB).changeRole(ANA, Role.TENANT_USER))
				.isInstanceOf(PermissionDeniedException.class);
		assertThatThrownBy(() -> service(Optional.empty()).changeRole(BOB, Role.TENANT_VIEWER))
				.isInstanceOf(PermissionDeniedException.class);

		when(tenantView.isViewingOtherTenant()).thenReturn(true);
		assertThatThrownBy(() -> signedInAs(ANA).changeRole(BOB, Role.TENANT_VIEWER))
				.isInstanceOf(TenantAccessDeniedException.class);

		when(tenantView.isViewingOtherTenant()).thenReturn(false);
		workspace(TenantType.PERSONAL);
		assertThatThrownBy(() -> signedInAs(ANA).changeRole(BOB, Role.TENANT_VIEWER))
				.isInstanceOf(TenantAccessDeniedException.class);
		verify(users, never()).save(any());
	}
}
