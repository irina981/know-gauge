package com.knowgauge.core.service.tenant;

import java.util.Objects;
import java.util.OptionalLong;

import org.springframework.stereotype.Service;

import com.knowgauge.core.context.CurrentRolesProvider;
import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.PermissionDeniedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.TenantLeavingConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Not transactional: the sign-in goes first, as when a workspace is deleted (ADR021), so a failing identity provider
 * changes nothing and the user can try again; then the user's row is soft deleted in one short transaction. Nothing
 * the user created is touched: their {@code created_by} ids keep naming the kept row.
 */
@Slf4j
@Service
public class TenantLeavingServiceImpl implements TenantLeavingService {

	private final UserRepository userRepository;
	private final TenantRepository tenantRepository;
	private final IdentityProvider identityProvider;
	private final CurrentRolesProvider rolesProvider;
	private final ExecutionContext executionContext;
	private final TenantLeavingTransactionalServiceImpl transactional;

	public TenantLeavingServiceImpl(UserRepository userRepository, TenantRepository tenantRepository,
			IdentityProvider identityProvider, CurrentRolesProvider rolesProvider, ExecutionContext executionContext,
			TenantLeavingTransactionalServiceImpl transactional) {
		this.userRepository = userRepository;
		this.tenantRepository = tenantRepository;
		this.identityProvider = identityProvider;
		this.rolesProvider = rolesProvider;
		this.executionContext = executionContext;
		this.transactional = transactional;
	}

	@Override
	public LeftTenant leave() {
		OptionalLong userId = executionContext.userId();
		if (rolesProvider.currentRoles().isEmpty() || userId.isEmpty()) {
			throw new PermissionDeniedException("Leaving an organization needs a signed-in user.");
		}
		User user = userRepository.findById(userId.getAsLong())
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId.getAsLong()));
		// The user's own tenant, not one an ADMIN views with X-KG-Tenant (ADR013).
		Tenant tenant = tenantRepository.findById(user.getTenantId())
				.orElseThrow(() -> new ResourceNotFoundException("Workspace not found: " + user.getTenantId()));
		requireLeavable(user, tenant);

		log.info("User {} leaves tenant {} ({})", user.getId(), tenant.getId(), tenant.getName());
		deleteSignIn(user);
		transactional.deleteUser(user.getId());
		log.info("User {} left tenant {}; their content stays", user.getId(), tenant.getId());
		return new LeftTenant(tenant.getId(), user.getId(), user.getExternalId());
	}

	private void requireLeavable(User user, Tenant tenant) {
		if (user.hasRole(Role.ADMIN)) {
			throw new TenantLeavingConflictException(
					"An application admin cannot leave: an admin's account is never deleted.");
		}
		if (tenant.getType() != TenantType.ORGANIZATION) {
			throw new TenantLeavingConflictException(
					"Only an organization can be left. A personal workspace is deleted instead.");
		}
		if (user.hasRole(Role.TENANT_ADMIN) && userRepository.findByTenantId(tenant.getId()).stream()
				.noneMatch(other -> !Objects.equals(other.getId(), user.getId()) && other.hasRole(Role.TENANT_ADMIN))) {
			throw new TenantLeavingConflictException(
					"You are the last admin of this organization. Make someone else an admin first, or delete the organization.");
		}
	}

	private void deleteSignIn(User user) {
		if (identityProvider.isEnabled()) {
			identityProvider.deleteUser(user.getExternalId());
		} else {
			log.warn("Identity provider not configured: the sign-in of user {} ({}) was not deleted", user.getId(),
					user.getExternalId());
		}
	}
}
