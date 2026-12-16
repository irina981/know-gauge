package com.knowgauge.core.service.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.IdentityProviderException;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.StorageNotFoundException;
import com.knowgauge.core.exception.StorageUnavailableException;
import com.knowgauge.core.exception.TenantDeletionConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.DocumentRepository;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.service.access.RolePermissions;
import com.knowgauge.core.service.account.AccessChangedEvent;

/** Deleting a personal workspace with its account (ADR021). */
class TenantDeletionServiceImplTest {

	private static final long TENANT = 7L;
	private static final long OWNER = 70L;
	private static final long SOMEONE = 71L;

	private final TenantRepository tenants = mock(TenantRepository.class);
	private final UserRepository users = mock(UserRepository.class);
	private final DocumentRepository documents = mock(DocumentRepository.class);
	private final StorageService storage = mock(StorageService.class);
	private final IdentityProvider identity = mock(IdentityProvider.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final TenantDeletionTransactionalServiceImpl transactional = mock(TenantDeletionTransactionalServiceImpl.class);
	private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);

	private TenantDeletionService as(long userId, Role role) {
		when(context.tenantId()).thenReturn(TENANT);
		when(context.userId()).thenReturn(OptionalLong.of(userId));
		RolePermissions permissions = new RolePermissions(() -> Optional.of(Set.of(role)), context,
				mock(TestRepository.class));
		return new TenantDeletionServiceImpl(tenants, users, documents, storage, identity, permissions, context,
				transactional, events);
	}

	private void workspace(TenantType type) {
		when(identity.isEnabled()).thenReturn(true);
		when(tenants.findById(TENANT)).thenReturn(
				Optional.of(Tenant.builder().id(TENANT).type(type).name("Ana's workspace").ownerUserId(OWNER).build()));
		when(users.findByTenantId(TENANT))
				.thenReturn(List.of(User.builder().id(OWNER).tenantId(TENANT).externalId("ana-subject").build()));
		when(documents.findStorageKeysByTenantId(TENANT)).thenReturn(List.of("7/a.pdf", "7/b.pdf"));
		when(transactional.deleteRows(argThat(d -> d != null && d.getId() == TENANT), any(), any())).thenReturn(true);
	}

	@Test
	void theOwnerDeletesTheSignInThenFilesAndEmbeddingsThenTheRows() {
		workspace(TenantType.PERSONAL);

		TenantDeletionService.DeletedTenant deleted = as(OWNER, Role.TENANT_ADMIN).deleteOwnTenant();

		assertThat(deleted.tenantId()).isEqualTo(TENANT);
		assertThat(deleted.userSubjects()).containsExactly("ana-subject");
		InOrder order = inOrder(identity, transactional, storage, events);
		order.verify(identity).deleteUser("ana-subject");
		order.verify(transactional).deleteEmbeddings(TENANT);
		order.verify(storage).delete("7/a.pdf");
		order.verify(storage).delete("7/b.pdf");
		order.verify(transactional).deleteRows(argThat(d -> d != null && d.getId() == TENANT), any(), eq(OWNER));
		// Emailed only now, to the users read before (KG-79).
		order.verify(events).publishEvent(any(AccessChangedEvent.class));
	}

	@Test
	void anAdminDeletesSomeoneElsesWorkspace() {
		workspace(TenantType.PERSONAL);

		as(SOMEONE, Role.ADMIN).deleteTenant(TENANT);

		verify(transactional).deleteRows(argThat(d -> d != null && d.getId() == TENANT), any(), any());
	}

	@Test
	void anotherUserDeletesNothing() {
		workspace(TenantType.PERSONAL);

		assertThatThrownBy(() -> as(SOMEONE, Role.TENANT_ADMIN).deleteOwnTenant())
				.isInstanceOf(PermissionDeniedException.class);
		verifyNothingDeleted();
	}

	@Test
	void anOrganizationGoesWithEveryMembersAccount() {
		workspace(TenantType.ORGANIZATION);
		when(users.findByTenantId(TENANT)).thenReturn(List.of(
				User.builder().id(OWNER).tenantId(TENANT).externalId("ana-subject").roles(Set.of(Role.TENANT_ADMIN))
						.build(),
				User.builder().id(SOMEONE).tenantId(TENANT).externalId("boris-subject").roles(Set.of(Role.TENANT_USER))
						.build()));

		TenantDeletionService.DeletedTenant deleted = as(OWNER, Role.TENANT_ADMIN).deleteOwnTenant();

		assertThat(deleted.userSubjects()).containsExactlyInAnyOrder("ana-subject", "boris-subject");
		verify(identity).deleteUser("ana-subject");
		verify(identity).deleteUser("boris-subject");
		verify(transactional).deleteRows(argThat(d -> d != null && d.getId() == TENANT), any(), eq(OWNER));
		ArgumentCaptor<AccessChangedEvent> event = ArgumentCaptor.forClass(AccessChangedEvent.class);
		verify(events).publishEvent(event.capture());
		assertThat(event.getValue().change()).isEqualTo(AccessChange.TENANT_DELETED);
		assertThat(event.getValue().users()).extracting(User::getId).containsExactly(OWNER, SOMEONE);
	}

	@Test
	void anOrganizationWithAnApplicationAdminInItIsKept() {
		workspace(TenantType.ORGANIZATION);
		when(users.findByTenantId(TENANT)).thenReturn(List.of(User.builder().id(SOMEONE).tenantId(TENANT)
				.externalId("admin-subject").roles(Set.of(Role.ADMIN, Role.TENANT_USER)).build()));

		assertThatThrownBy(() -> as(OWNER, Role.ADMIN).deleteTenant(TENANT))
				.isInstanceOf(TenantDeletionConflictException.class).hasMessageContaining("organization");
		verify(identity, never()).deleteUser(anyString());
		verifyNothingDeleted();
	}

	@Test
	void librariesAreNotDeleted() {
		workspace(TenantType.LIBRARY);
		assertThatThrownBy(() -> as(SOMEONE, Role.ADMIN).deleteTenant(TENANT))
				.isInstanceOf(TenantDeletionConflictException.class).hasMessageContaining("library");
		verifyNothingDeleted();
	}

	@Test
	void anApplicationAdminsWorkspaceIsNeverDeleted() {
		workspace(TenantType.PERSONAL);
		User admin = User.builder().id(OWNER).tenantId(TENANT).externalId("ana-subject")
				.roles(Set.of(Role.ADMIN, Role.TENANT_ADMIN)).build();
		when(users.findByTenantId(TENANT)).thenReturn(List.of(admin));

		assertThatThrownBy(() -> as(OWNER, Role.ADMIN).deleteOwnTenant())
				.isInstanceOf(TenantDeletionConflictException.class).hasMessageContaining("admin");
		assertThatThrownBy(() -> as(SOMEONE, Role.ADMIN).deleteTenant(TENANT))
				.isInstanceOf(TenantDeletionConflictException.class);

		// Also when the admin owns it without working in it.
		when(users.findByTenantId(TENANT)).thenReturn(List.of());
		when(users.findById(OWNER)).thenReturn(Optional.of(admin));
		assertThatThrownBy(() -> as(SOMEONE, Role.ADMIN).deleteTenant(TENANT))
				.isInstanceOf(TenantDeletionConflictException.class);

		verify(identity, never()).deleteUser(anyString());
		verifyNothingDeleted();
	}

	@Test
	void anUnknownWorkspaceIsNotFound() {
		when(tenants.findById(TENANT)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> as(SOMEONE, Role.ADMIN).deleteTenant(TENANT))
				.isInstanceOf(ResourceNotFoundException.class);
	}

	@Test
	void aFailingStorageKeepsTheRowsSoTheCallCanBeRepeated() {
		workspace(TenantType.PERSONAL);
		doThrow(new StorageUnavailableException("down", null)).when(storage).delete("7/b.pdf");

		assertThatThrownBy(() -> as(OWNER, Role.TENANT_ADMIN).deleteOwnTenant())
				.isInstanceOf(StorageUnavailableException.class);
		verify(transactional, never()).deleteRows(any(), any(), any());
		verify(events, never()).publishEvent(any(Object.class));
	}

	@Test
	void aFailingIdentityProviderDeletesNothing() {
		workspace(TenantType.PERSONAL);
		doThrow(new IdentityProviderException("Keycloak is down")).when(identity).deleteUser("ana-subject");

		assertThatThrownBy(() -> as(OWNER, Role.TENANT_ADMIN).deleteOwnTenant())
				.isInstanceOf(IdentityProviderException.class);
		verifyNothingDeleted();
	}

	@Test
	void withoutAnIdentityProviderTheDataIsStillDeleted() {
		workspace(TenantType.PERSONAL);
		when(identity.isEnabled()).thenReturn(false);

		as(OWNER, Role.TENANT_ADMIN).deleteOwnTenant();

		verify(identity, never()).deleteUser(anyString());
		verify(transactional).deleteRows(argThat(d -> d != null && d.getId() == TENANT), any(), any());
	}

	@Test
	void aFileAlreadyGoneIsFine() {
		workspace(TenantType.PERSONAL);
		doThrow(new StorageNotFoundException("gone", null)).when(storage).delete("7/a.pdf");

		as(OWNER, Role.TENANT_ADMIN).deleteOwnTenant();

		verify(transactional).deleteRows(argThat(d -> d != null && d.getId() == TENANT), any(), any());
	}

	// ---------------- the workspace a user left by joining another ----------------

	@Test
	void thePersonalWorkspaceTheOwnerLeftIsDeletedWithoutAnAccount() {
		workspace(TenantType.PERSONAL);
		when(users.findByTenantId(TENANT)).thenReturn(List.of());

		assertThat(as(OWNER, Role.TENANT_ADMIN).deleteLeftTenant(TENANT, OWNER)).isTrue();

		verify(identity, never()).deleteUser(anyString());
		verify(storage).delete("7/a.pdf");
		verify(transactional).deleteRows(argThat(d -> d != null && d.getId() == TENANT), any(), any());
	}

	@Test
	void aLeftWorkspaceIsKeptUnlessItIsTheUsersOwnEmptyPersonalOne() {
		TenantDeletionService service = as(OWNER, Role.TENANT_ADMIN);

		workspace(TenantType.ORGANIZATION);
		when(users.findByTenantId(TENANT)).thenReturn(List.of());
		assertThat(service.deleteLeftTenant(TENANT, OWNER)).isFalse();

		workspace(TenantType.PERSONAL);
		when(users.findByTenantId(TENANT)).thenReturn(List.of());
		assertThat(service.deleteLeftTenant(TENANT, SOMEONE)).isFalse();

		// Still someone in it (the user did not really leave): kept.
		workspace(TenantType.PERSONAL);
		assertThat(service.deleteLeftTenant(TENANT, OWNER)).isFalse();

		when(tenants.findById(TENANT)).thenReturn(Optional.empty());
		assertThat(service.deleteLeftTenant(TENANT, OWNER)).isFalse();
		verifyNothingDeleted();
	}

	@Test
	void theWorkspaceAnAdminLeftIsKept() {
		workspace(TenantType.PERSONAL);
		when(users.findByTenantId(TENANT)).thenReturn(List.of());
		when(users.findById(OWNER)).thenReturn(Optional.of(
				User.builder().id(OWNER).externalId("ana-subject").roles(Set.of(Role.ADMIN, Role.TENANT_ADMIN)).build()));

		assertThat(as(OWNER, Role.ADMIN).deleteLeftTenant(TENANT, OWNER)).isFalse();

		verifyNothingDeleted();
	}

	private void verifyNothingDeleted() {
		verify(transactional, never()).deleteEmbeddings(any());
		verify(transactional, never()).deleteRows(any(), any(), any());
		verify(storage, never()).delete(anyString());
	}
}
