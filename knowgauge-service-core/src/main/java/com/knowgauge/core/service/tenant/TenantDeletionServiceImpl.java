package com.knowgauge.core.service.tenant;

import java.util.List;
import java.util.Objects;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.StorageNotFoundException;
import com.knowgauge.core.exception.TenantDeletionConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.DocumentRepository;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.service.access.RolePermissions;
import com.knowgauge.core.service.account.AccessChangedEvent;

import lombok.extern.slf4j.Slf4j;

/**
 * Not transactional: the external deletions (the users' sign-ins, embeddings in their own schema, stored files) run
 * first and the rows last, in one short transaction. A failure on the way leaves the tenant in place, so the same call can be repeated;
 * each step skips what an earlier attempt already removed (ADR021).
 */
@Slf4j
@Service
public class TenantDeletionServiceImpl implements TenantDeletionService {

	private final TenantRepository tenantRepository;
	private final UserRepository userRepository;
	private final DocumentRepository documentRepository;
	private final StorageService storageService;
	private final IdentityProvider identityProvider;
	private final RolePermissions permissions;
	private final ExecutionContext executionContext;
	private final TenantDeletionTransactionalServiceImpl transactional;
	private final ApplicationEventPublisher eventPublisher;

	public TenantDeletionServiceImpl(TenantRepository tenantRepository, UserRepository userRepository,
			DocumentRepository documentRepository, StorageService storageService, IdentityProvider identityProvider,
			RolePermissions permissions, ExecutionContext executionContext, TenantDeletionTransactionalServiceImpl transactional,
			ApplicationEventPublisher eventPublisher) {
		this.tenantRepository = tenantRepository;
		this.userRepository = userRepository;
		this.documentRepository = documentRepository;
		this.storageService = storageService;
		this.identityProvider = identityProvider;
		this.permissions = permissions;
		this.executionContext = executionContext;
		this.transactional = transactional;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public DeletedTenant deleteOwnTenant() {
		return delete(executionContext.tenantId());
	}

	@Override
	public DeletedTenant deleteTenant(Long tenantId) {
		return delete(tenantId);
	}

	@Override
	public boolean deleteLeftTenant(Long tenantId, Long userId) {
		Tenant tenant = tenantRepository.findById(tenantId).orElse(null);
		if (tenant == null || tenant.getType() != TenantType.PERSONAL
				|| !Objects.equals(tenant.getOwnerUserId(), userId)) {
			return false;
		}
		if (userRepository.findById(userId).map(user -> user.hasRole(Role.ADMIN)).orElse(false)) {
			log.info("Tenant {} left by admin user {} is kept: an admin's workspace is never deleted", tenantId, userId);
			return false;
		}
		List<User> users = userRepository.findByTenantId(tenantId);
		if (!users.isEmpty()) {
			log.warn("Tenant {} left by user {} still has users {}; not deleted", tenantId, userId,
					users.stream().map(User::getId).toList());
			return false;
		}
		delete(tenant, users);
		return true;
	}

	private DeletedTenant delete(Long tenantId) {
		Tenant tenant = tenantRepository.findById(tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Workspace not found: " + tenantId));
		permissions.requireDeleteTenant(tenant);
		requireDeletable(tenant);
		List<User> users = userRepository.findByTenantId(tenantId);
		requireNoAdmin(tenant, users);
		return delete(tenant, users);
	}

	/** The application admins' accounts, and with them their workspaces, are never deleted (KG-70). */
	private void requireNoAdmin(Tenant tenant, List<User> users) {
		boolean admin = users.stream().anyMatch(user -> user.hasRole(Role.ADMIN))
				|| (tenant.getOwnerUserId() != null && userRepository.findById(tenant.getOwnerUserId())
						.map(owner -> owner.hasRole(Role.ADMIN)).orElse(false));
		if (admin) {
			throw new TenantDeletionConflictException(tenant.getType() == TenantType.ORGANIZATION
					? "An application admin is a member of this organization, and an admin's account is never deleted."
					: "An application admin's account and workspace cannot be deleted.");
		}
	}

	private DeletedTenant delete(Tenant tenant, List<User> users) {
		Long tenantId = tenant.getId();
		log.info("Deleting tenant {} ({}, {}) with users {} for user {}", tenantId, tenant.getType(), tenant.getName(),
				users.stream().map(User::getId).toList(), executionContext.userId().orElse(-1));

		Long deletedBy = executionContext.userId().stream().boxed().findFirst().orElse(null);
		// Read now: an organization's admin is deleted with it.
		User changedBy = deletedBy == null ? null : userRepository.findById(deletedBy).orElse(null);

		// First: if this fails, nothing is deleted and the user can still sign in and try again.
		users.forEach(this::deleteSignIn);
		long embeddings = transactional.deleteEmbeddings(tenantId);
		List<String> storageKeys = documentRepository.findStorageKeysByTenantId(tenantId);
		storageKeys.forEach(this::deleteStoredFile);
		boolean deleted = transactional.deleteRows(tenant, users, deletedBy);

		log.info("Deleted tenant {}: {} users, {} stored files, {} embeddings", tenantId, users.size(),
				storageKeys.size(), embeddings);
		if (deleted && !users.isEmpty()) {
			// Only now, to the addresses read before, so a deletion that fails on the way is not announced (KG-79).
			eventPublisher.publishEvent(
					new AccessChangedEvent(AccessChange.TENANT_DELETED, users, tenant, null, changedBy));
		}
		return new DeletedTenant(tenantId, users.stream().map(User::getExternalId).toList());
	}

	private void deleteSignIn(User user) {
		if (identityProvider.isEnabled()) {
			identityProvider.deleteUser(user.getExternalId());
		} else {
			log.warn("Identity provider not configured: the sign-in of user {} ({}) was not deleted", user.getId(),
					user.getExternalId());
		}
	}

	/** A file already gone (an earlier, interrupted deletion) is fine. */
	private void deleteStoredFile(String storageKey) {
		try {
			storageService.delete(storageKey);
		} catch (StorageNotFoundException e) {
			log.info("Stored file {} was already deleted", storageKey);
		}
	}

	/** A personal workspace or an organization, with all its users (KG-51); a shared library never. */
	private static void requireDeletable(Tenant tenant) {
		if (tenant.getType() == TenantType.LIBRARY) {
			throw new TenantDeletionConflictException("A shared library cannot be deleted.");
		}
	}
}
