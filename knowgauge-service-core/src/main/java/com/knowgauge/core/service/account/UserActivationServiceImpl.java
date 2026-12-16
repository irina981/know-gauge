package com.knowgauge.core.service.account;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import com.knowgauge.core.context.CurrentRolesProvider;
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
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Not transactional: the identity provider is called between short transactions. Deactivating marks the user first
 * (their requests are refused from then on) and then disables the sign-in; if that fails, the mark is taken back, so
 * the user is never left deactivated here but able to sign in without the caller hearing of it. Reactivating enables
 * the sign-in first, then clears the mark.
 */
@Slf4j
@Service
public class UserActivationServiceImpl implements UserActivationService {

	private final UserRepository userRepository;
	private final TenantRepository tenantRepository;
	private final IdentityProvider identityProvider;
	private final CurrentRolesProvider rolesProvider;
	private final ExecutionContext executionContext;
	private final TenantViewProvider tenantView;
	private final UserActivationTransactionalServiceImpl transactional;
	private final ApplicationEventPublisher eventPublisher;

	public UserActivationServiceImpl(UserRepository userRepository, TenantRepository tenantRepository,
			IdentityProvider identityProvider, CurrentRolesProvider rolesProvider, ExecutionContext executionContext,
			TenantViewProvider tenantView, UserActivationTransactionalServiceImpl transactional,
			ApplicationEventPublisher eventPublisher) {
		this.userRepository = userRepository;
		this.tenantRepository = tenantRepository;
		this.identityProvider = identityProvider;
		this.rolesProvider = rolesProvider;
		this.executionContext = executionContext;
		this.tenantView = tenantView;
		this.transactional = transactional;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public ChangedUser deactivateInOwnTenant(Long userId) {
		Long callerId = requireRole(Role.TENANT_ADMIN, "Only an admin of this workspace can deactivate its users.");
		User user = userOfOwnOrganization(userId);
		refuseSelfAndAdmins(user, callerId);
		if (user.hasRole(Role.TENANT_ADMIN) && isLastActiveTenantAdmin(user)) {
			throw new UserActivationConflictException("The last active admin of this workspace cannot be deactivated.");
		}
		return deactivate(user, callerId);
	}

	@Override
	public ChangedUser activateInOwnTenant(Long userId) {
		requireRole(Role.TENANT_ADMIN, "Only an admin of this workspace can reactivate its users.");
		return activate(userOfOwnOrganization(userId));
	}

	@Override
	public ChangedUser deactivatePersonal(Long userId) {
		Long callerId = requireRole(Role.ADMIN, "Only an application admin can deactivate this user.");
		User user = personalUser(userId);
		refuseSelfAndAdmins(user, callerId);
		return deactivate(user, callerId);
	}

	@Override
	public ChangedUser activatePersonal(Long userId) {
		requireRole(Role.ADMIN, "Only an application admin can reactivate this user.");
		return activate(personalUser(userId));
	}

	private ChangedUser deactivate(User user, Long callerId) {
		ChangedUser changed = new ChangedUser(user.getId(), user.getExternalId());
		AccessChangedEvent event = event(AccessChange.DEACTIVATED, user, callerId);
		if (!user.isActive() || !transactional.deactivate(user.getId(), callerId)) {
			return changed;
		}
		try {
			setSignInEnabled(user, false);
		} catch (IdentityProviderException e) {
			transactional.activate(user.getId(), callerId);
			log.warn("Tenant {} - user {} stays active: their sign-in could not be disabled", user.getTenantId(),
					user.getId());
			throw e;
		}
		log.info("Tenant {} - user {} deactivated by user {}", user.getTenantId(), user.getId(), callerId);
		eventPublisher.publishEvent(event);
		return changed;
	}

	private ChangedUser activate(User user) {
		ChangedUser changed = new ChangedUser(user.getId(), user.getExternalId());
		if (user.isActive()) {
			return changed;
		}
		Long callerId = executionContext.userId().orElseThrow();
		AccessChangedEvent event = event(AccessChange.REACTIVATED, user, callerId);
		setSignInEnabled(user, true);
		boolean activated = transactional.activate(user.getId(), callerId);
		log.info("Tenant {} - user {} reactivated by user {}", user.getTenantId(), user.getId(), callerId);
		if (activated) {
			eventPublisher.publishEvent(event);
		}
		return changed;
	}

	/** Read before the change, published once it is complete, the sign-in included: the user is emailed (KG-79). */
	private AccessChangedEvent event(AccessChange change, User user, Long callerId) {
		return new AccessChangedEvent(change, List.of(user), tenantRepository.findById(user.getTenantId()).orElse(null),
				null, userRepository.findById(callerId).orElse(null));
	}

	private void setSignInEnabled(User user, boolean enabled) {
		if (identityProvider.isEnabled()) {
			identityProvider.setEnabled(user.getExternalId(), enabled);
		} else {
			log.warn("Identity provider not configured: the sign-in of user {} ({}) was not {}", user.getId(),
					user.getExternalId(), enabled ? "enabled" : "disabled");
		}
	}

	private static void refuseSelfAndAdmins(User user, Long callerId) {
		if (Objects.equals(user.getId(), callerId)) {
			throw new UserActivationConflictException("You cannot deactivate yourself.");
		}
		if (user.hasRole(Role.ADMIN)) {
			throw new UserActivationConflictException("An application admin cannot be deactivated.");
		}
	}

	private boolean isLastActiveTenantAdmin(User user) {
		return userRepository.findByTenantId(user.getTenantId()).stream()
				.noneMatch(other -> !Objects.equals(other.getId(), user.getId()) && other.isActive()
						&& other.hasRole(Role.TENANT_ADMIN));
	}

	/** @return the signed-in user's id, if they have the role */
	private Long requireRole(Role role, String refusal) {
		Optional<Set<Role>> roles = rolesProvider.currentRoles();
		OptionalLong userId = executionContext.userId();
		if (roles.isEmpty() || userId.isEmpty()) {
			throw new PermissionDeniedException("Changing whether a user is active needs a signed-in user.");
		}
		if (!roles.get().contains(role)) {
			throw new PermissionDeniedException(refusal);
		}
		return userId.getAsLong();
	}

	/** A user of the caller's own organization; an ADMIN viewing another workspace reads it only (ADR013). */
	private User userOfOwnOrganization(Long userId) {
		if (tenantView.isViewingOtherTenant()) {
			throw new TenantAccessDeniedException("Another user's workspace is read-only.");
		}
		long tenantId = executionContext.tenantId();
		tenantRepository.findById(tenantId).filter(t -> t.getType() == TenantType.ORGANIZATION)
				.orElseThrow(() -> new TenantAccessDeniedException(
						"Only an organization workspace has users and settings to manage."));
		// Another workspace's user looks like an unknown one (tenant isolation).
		return userRepository.findById(userId).filter(u -> Objects.equals(u.getTenantId(), tenantId))
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
	}

	/** The user of a personal workspace; others are their tenant admins' to manage. */
	private User personalUser(Long userId) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
		boolean personal = user.getTenantId() != null && tenantRepository.findById(user.getTenantId())
				.map(Tenant::getType).filter(type -> type == TenantType.PERSONAL).isPresent();
		if (!personal) {
			throw new UserActivationConflictException(
					"Only a personal workspace's user is deactivated here; an organization's admins manage its users.");
		}
		return user;
	}
}
