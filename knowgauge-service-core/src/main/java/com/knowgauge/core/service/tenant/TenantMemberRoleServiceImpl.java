package com.knowgauge.core.service.tenant;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.context.CurrentRolesProvider;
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

import lombok.extern.slf4j.Slf4j;

/**
 * One short transaction: no external calls. Two tenant admins demoting each other at the same moment could both pass
 * the last-admin check; as when leaving (ADR021), an {@code ADMIN} then invites a new tenant admin.
 */
@Slf4j
@Service
public class TenantMemberRoleServiceImpl implements TenantMemberRoleService {

	private static final Set<Role> TENANT_ROLES = EnumSet.of(Role.TENANT_ADMIN, Role.TENANT_USER, Role.TENANT_VIEWER);

	private final UserRepository userRepository;
	private final TenantRepository tenantRepository;
	private final UserWriter userWriter;
	private final CurrentRolesProvider rolesProvider;
	private final ExecutionContext executionContext;
	private final TenantViewProvider tenantView;
	private final ApplicationEventPublisher eventPublisher;

	public TenantMemberRoleServiceImpl(UserRepository userRepository, TenantRepository tenantRepository,
			UserWriter userWriter, CurrentRolesProvider rolesProvider, ExecutionContext executionContext, TenantViewProvider tenantView,
			ApplicationEventPublisher eventPublisher) {
		this.userRepository = userRepository;
		this.tenantRepository = tenantRepository;
		this.userWriter = userWriter;
		this.rolesProvider = rolesProvider;
		this.executionContext = executionContext;
		this.tenantView = tenantView;
		this.eventPublisher = eventPublisher;
	}

	@Override
	@Transactional
	public User changeRole(Long userId, Role role) {
		if (role == null || !TENANT_ROLES.contains(role)) {
			throw new IllegalArgumentException("The role must be TENANT_ADMIN, TENANT_USER or TENANT_VIEWER.");
		}
		Long callerId = requireTenantAdmin();
		Tenant tenant = requireOwnOrganization();
		// Another workspace's user looks like an unknown one (tenant isolation).
		User user = userRepository.findById(userId).filter(u -> Objects.equals(u.getTenantId(), tenant.getId()))
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
		if (user.hasRole(role)) {
			return user;
		}
		if (user.hasRole(Role.TENANT_ADMIN) && isLastTenantAdmin(user)) {
			throw new TenantRoleChangeConflictException(Objects.equals(user.getId(), callerId)
					? "You are the last admin of this workspace. Make someone else an admin first."
					: "The last admin of this workspace keeps the admin role.");
		}

		Set<Role> roles = EnumSet.noneOf(Role.class);
		if (user.getRoles() != null) {
			roles.addAll(user.getRoles());
		}
		roles.removeAll(TENANT_ROLES);
		roles.add(role);
		User saved = userWriter.changeRoles(user, roles);
		log.info("Tenant {} - user {} changed the role of user {} to {}", tenant.getId(), callerId, user.getId(),
				role);
		// The user is emailed after the commit (KG-79).
		eventPublisher.publishEvent(new AccessChangedEvent(AccessChange.ROLE_CHANGED, List.of(saved), tenant, role,
				userRepository.findById(callerId).orElse(null)));
		return saved;
	}

	private boolean isLastTenantAdmin(User user) {
		return userRepository.findByTenantId(user.getTenantId()).stream()
				.noneMatch(other -> !Objects.equals(other.getId(), user.getId()) && other.isActive()
						&& other.hasRole(Role.TENANT_ADMIN));
	}

	/** @return the signed-in tenant admin's user id */
	private Long requireTenantAdmin() {
		Optional<Set<Role>> roles = rolesProvider.currentRoles();
		OptionalLong userId = executionContext.userId();
		if (roles.isEmpty() || userId.isEmpty()) {
			throw new PermissionDeniedException("Changing a role needs a signed-in user.");
		}
		if (!roles.get().contains(Role.TENANT_ADMIN)) {
			throw new PermissionDeniedException("Only an admin of this workspace can change its users' roles.");
		}
		return userId.getAsLong();
	}

	/** The caller's own organization; an ADMIN viewing another workspace reads it only (ADR013). */
	private Tenant requireOwnOrganization() {
		if (tenantView.isViewingOtherTenant()) {
			throw new TenantAccessDeniedException("Another user's workspace is read-only.");
		}
		long tenantId = executionContext.tenantId();
		return tenantRepository.findById(tenantId).filter(t -> t.getType() == TenantType.ORGANIZATION)
				.orElseThrow(() -> new TenantAccessDeniedException(
						"Only an organization workspace has users and settings to manage."));
	}
}
