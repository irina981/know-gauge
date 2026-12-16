package com.knowgauge.core.service.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.context.TenantViewProvider;
import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.TenantAccessDeniedException;
import com.knowgauge.core.exception.TenantMemberRemovalConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.AttemptRepository;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.service.account.AccessChangedEvent;
import com.knowgauge.core.service.tenant.TenantMemberRemovalService.RemovedMember;

/**
 * A member leaves their organization (KG-77) or a tenant admin removes them (KG-65); either way the account goes the
 * same way and what they created stays.
 */
class TenantMemberRemovalServiceImplTest {

	private static final long TENANT = 7L;
	private static final long OTHER_TENANT = 8L;
	private static final long ANA = 70L;
	private static final long BOB = 71L;

	private final TenantRepository tenants = mock(TenantRepository.class);
	private final UserRepository users = mock(UserRepository.class);
	private final AttemptRepository attempts = mock(AttemptRepository.class);
	private final IdentityProvider identity = mock(IdentityProvider.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final TenantViewProvider tenantView = mock(TenantViewProvider.class);
	private final TenantMemberRemovalTransactionalServiceImpl transactional = mock(
			TenantMemberRemovalTransactionalServiceImpl.class);
	private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
	private final List<User> members = new ArrayList<>();

	@BeforeEach
	void setUp() {
		when(identity.isEnabled()).thenReturn(true);
		when(context.tenantId()).thenReturn(TENANT);
		when(users.findByTenantId(TENANT)).thenReturn(members);
		when(attempts.findTestCreatorIdsWithAttempts(TENANT)).thenReturn(Set.of());
		when(transactional.deleteUser(any(), anyLong())).thenReturn(true);
		workspace(TenantType.ORGANIZATION);
	}

	private TenantMemberRemovalService signedInAs(long userId) {
		when(context.userId()).thenReturn(OptionalLong.of(userId));
		Set<Role> roles = members.stream().filter(u -> u.getId() == userId).findFirst().orElseThrow().getRoles();
		return service(Optional.of(roles));
	}

	private TenantMemberRemovalService service(Optional<Set<Role>> roles) {
		return new TenantMemberRemovalServiceImpl(users, tenants, attempts, identity, () -> roles, context, tenantView,
				transactional, events);
	}

	private void workspace(TenantType type) {
		when(tenants.findById(TENANT))
				.thenReturn(Optional.of(Tenant.builder().id(TENANT).type(type).name("Acme").build()));
	}

	private void member(long id, Role... roles) {
		member(id, TENANT, roles);
	}

	private void member(long id, long tenant, Role... roles) {
		User user = User.builder().id(id).tenantId(tenant).externalId("subject-" + id).roles(Set.of(roles)).build();
		if (tenant == TENANT) {
			members.add(user);
		}
		when(users.findById(id)).thenReturn(Optional.of(user));
	}

	private void assertNothingDeleted() {
		verify(identity, never()).deleteUser(anyString());
		verify(transactional, never()).deleteUser(any(), anyLong());
	}

	@Nested
	class Leaving {

		@Test
		void aMemberLeavesTheSignInGoesFirstThenTheRow() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_USER);

			RemovedMember left = signedInAs(BOB).leave();

			assertThat(left).isEqualTo(new RemovedMember(TENANT, BOB, "subject-71"));
			InOrder order = inOrder(identity, transactional);
			order.verify(identity).deleteUser("subject-71");
			order.verify(transactional).deleteUser(argThat(u -> u.getId() == BOB), eq(BOB));
			verify(events, never()).publishEvent(any(Object.class));
		}

		@Test
		void aViewerMayLeaveToo() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_VIEWER);

			signedInAs(BOB).leave();

			verify(transactional).deleteUser(argThat(u -> u.getId() == BOB), eq(BOB));
		}

		@Test
		void aTenantAdminLeavesWhenAnotherAdminStays() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_ADMIN);

			signedInAs(ANA).leave();

			verify(transactional).deleteUser(argThat(u -> u.getId() == ANA), eq(ANA));
		}

		@Test
		void theLastTenantAdminCannotLeave() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_USER);

			assertThatThrownBy(() -> signedInAs(ANA).leave())
					.isInstanceOf(TenantMemberRemovalConflictException.class).hasMessageContaining("You are the last admin");
			assertNothingDeleted();
		}

		/** Like being removed (KG-65): their tests' results would name someone who is gone. */
		@Test
		void aMemberWhoCreatedTestsWithAttemptsCannotLeave() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_USER);
			when(attempts.findTestCreatorIdsWithAttempts(TENANT)).thenReturn(Set.of(BOB));

			assertThatThrownBy(() -> signedInAs(BOB).leave())
					.isInstanceOf(TenantMemberRemovalConflictException.class).hasMessageContaining("you cannot leave");
			assertNothingDeleted();
		}

		@Test
		void aPersonalWorkspaceCannotBeLeft() {
			member(ANA, Role.TENANT_ADMIN);
			workspace(TenantType.PERSONAL);

			assertThatThrownBy(() -> signedInAs(ANA).leave())
					.isInstanceOf(TenantMemberRemovalConflictException.class).hasMessageContaining("personal");
			assertNothingDeleted();
		}

		@Test
		void anApplicationAdminCannotLeave() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_ADMIN, Role.ADMIN);

			assertThatThrownBy(() -> signedInAs(BOB).leave())
					.isInstanceOf(TenantMemberRemovalConflictException.class).hasMessageContaining("cannot leave");
			assertNothingDeleted();
		}

		@Test
		void nobodySignedInCannotLeave() {
			when(context.userId()).thenReturn(OptionalLong.of(ANA));

			assertThatThrownBy(() -> service(Optional.empty()).leave()).isInstanceOf(PermissionDeniedException.class);
			assertNothingDeleted();
		}

		@Test
		void aFailingSignInServiceKeepsTheAccount() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_USER);
			doThrow(new IdentityProviderException("down")).when(identity).deleteUser(any());

			assertThatThrownBy(() -> signedInAs(BOB).leave()).isInstanceOf(IdentityProviderException.class);
			verify(transactional, never()).deleteUser(any(), anyLong());
		}
	}

	@Nested
	class Removing {

		@Test
		void aTenantAdminRemovesAUserTheSignInGoesFirstThenTheRow() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_USER);

			RemovedMember removed = signedInAs(ANA).remove(BOB);

			InOrder order = inOrder(identity, transactional, events);
			order.verify(identity).deleteUser("subject-" + BOB);
			order.verify(transactional).deleteUser(argThat(u -> u.getId() == BOB), eq(ANA));
			order.verify(events).publishEvent(new AccessChangedEvent(AccessChange.REMOVED,
					List.of(users.findById(BOB).orElseThrow()), tenants.findById(TENANT).orElseThrow(), null,
					users.findById(ANA).orElseThrow()));
			assertThat(removed).isEqualTo(new RemovedMember(TENANT, BOB, "subject-" + BOB));
		}

		@Test
		void anotherTenantAdminCanBeRemoved() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_ADMIN);

			signedInAs(ANA).remove(BOB);

			verify(transactional).deleteUser(argThat(u -> u.getId() == BOB), eq(ANA));
		}

		@Test
		void withoutAnIdentityProviderOnlyTheRowIsDeleted() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_VIEWER);
			when(identity.isEnabled()).thenReturn(false);

			signedInAs(ANA).remove(BOB);

			verify(identity, never()).deleteUser(anyString());
			verify(transactional).deleteUser(argThat(u -> u.getId() == BOB), eq(ANA));
		}

		@Test
		void aUserOfAnotherWorkspaceIsNotFound() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, OTHER_TENANT, Role.TENANT_USER);

			assertThatThrownBy(() -> signedInAs(ANA).remove(BOB)).isInstanceOf(ResourceNotFoundException.class);
			assertThatThrownBy(() -> signedInAs(ANA).remove(999L)).isInstanceOf(ResourceNotFoundException.class);
			assertNothingDeleted();
		}

		@Test
		void yourselfIsRefused() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_ADMIN);

			assertThatThrownBy(() -> signedInAs(ANA).remove(ANA))
					.isInstanceOf(TenantMemberRemovalConflictException.class).hasMessageContaining("yourself");
			assertNothingDeleted();
		}

		@Test
		void anApplicationAdminIsRefused() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_ADMIN, Role.ADMIN);

			assertThatThrownBy(() -> signedInAs(ANA).remove(BOB))
					.isInstanceOf(TenantMemberRemovalConflictException.class).hasMessageContaining("cannot be removed");
			assertNothingDeleted();
		}

		/** Not reachable by a tenant admin of the workspace, who is another one; checked all the same. */
		@Test
		void theLastTenantAdminIsRefused() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_ADMIN);
			TenantMemberRemovalService service = signedInAs(ANA);
			members.removeIf(u -> u.getId() == ANA);

			assertThatThrownBy(() -> service.remove(BOB)).isInstanceOf(TenantMemberRemovalConflictException.class)
					.hasMessageContaining("last admin");
			assertNothingDeleted();
		}

		@Test
		void aUserWhoCreatedTestsWithAttemptsIsRefused() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_USER);
			when(attempts.findTestCreatorIdsWithAttempts(TENANT)).thenReturn(Set.of(BOB));

			assertThatThrownBy(() -> signedInAs(ANA).remove(BOB))
					.isInstanceOf(TenantMemberRemovalConflictException.class).hasMessageContaining("attempts");
			assertNothingDeleted();
		}

		@Test
		void onlyATenantAdminRemoves() {
			member(ANA, Role.TENANT_USER);
			member(BOB, Role.TENANT_USER);

			assertThatThrownBy(() -> signedInAs(ANA).remove(BOB)).isInstanceOf(PermissionDeniedException.class);
			assertNothingDeleted();
		}

		@Test
		void withoutASignedInUserNothingIsRemoved() {
			member(BOB, Role.TENANT_USER);
			when(context.userId()).thenReturn(OptionalLong.of(1L));

			assertThatThrownBy(() -> service(Optional.empty()).remove(BOB))
					.isInstanceOf(PermissionDeniedException.class);
			assertNothingDeleted();
		}

		@Test
		void aPersonalWorkspaceHasNoUsersToRemove() {
			member(ANA, Role.TENANT_ADMIN);
			member(BOB, Role.TENANT_USER);
			workspace(TenantType.PERSONAL);

			assertThatThrownBy(() -> signedInAs(ANA).remove(BOB)).isInstanceOf(TenantAccessDeniedException.class);
			assertNothingDeleted();
		}

		@Test
		void anAdminViewingAnotherWorkspaceRemovesNoOne() {
			member(ANA, Role.TENANT_ADMIN, Role.ADMIN);
			member(BOB, Role.TENANT_USER);
			when(tenantView.isViewingOtherTenant()).thenReturn(true);

			assertThatThrownBy(() -> signedInAs(ANA).remove(BOB)).isInstanceOf(TenantAccessDeniedException.class);
			assertNothingDeleted();
		}
	}
}
