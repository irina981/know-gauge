package com.knowgauge.core.service.tenant;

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

import lombok.extern.slf4j.Slf4j;

/**
 * {@link #leave()} and {@link #remove(Long)} only find the user and check the caller; both then go through
 * {@link #removeMember}, which applies the same rules and deletes the account the same way.
 * <p>
 * Not transactional: the sign-in goes first, as when a workspace is deleted (ADR021), so a failing identity provider
 * changes nothing and the call can be repeated; then the user's row is soft deleted in one short transaction. Nothing
 * the user created is touched: their {@code created_by} ids keep naming the kept row.
 */
@Slf4j
@Service
public class TenantMemberRemovalServiceImpl implements TenantMemberRemovalService {

	/** Why a member's account stays. */
	private enum Blocker {
		/** An application admin's account is never deleted (KG-70). */
		APPLICATION_ADMIN,
		/** An organization always keeps a tenant admin (KG-71). */
		LAST_TENANT_ADMIN,
		/** Their tests' results would name someone who is gone (KG-65). */
		TESTS_WITH_ATTEMPTS
	}

	private final UserRepository userRepository;
	private final TenantRepository tenantRepository;
	private final AttemptRepository attemptRepository;
	private final IdentityProvider identityProvider;
	private final CurrentRolesProvider rolesProvider;
	private final ExecutionContext executionContext;
	private final TenantViewProvider tenantView;
	private final TenantMemberRemovalTransactionalServiceImpl transactional;
	private final ApplicationEventPublisher eventPublisher;

	public TenantMemberRemovalServiceImpl(UserRepository userRepository, TenantRepository tenantRepository,
			AttemptRepository attemptRepository, IdentityProvider identityProvider, CurrentRolesProvider rolesProvider,
			ExecutionContext executionContext, TenantViewProvider tenantView,
			TenantMemberRemovalTransactionalServiceImpl transactional, ApplicationEventPublisher eventPublisher) {
		this.userRepository = userRepository;
		this.tenantRepository = tenantRepository;
		this.attemptRepository = attemptRepository;
		this.identityProvider = identityProvider;
		this.rolesProvider = rolesProvider;
		this.executionContext = executionContext;
		this.tenantView = tenantView;
		this.transactional = transactional;
		this.eventPublisher = eventPublisher;
	}

	@Override
	public RemovedMember leave() {
		OptionalLong userId = executionContext.userId();
		if (rolesProvider.currentRoles().isEmpty() || userId.isEmpty()) {
			throw new PermissionDeniedException("Leaving a workspace needs a signed-in user.");
		}
		User user = userRepository.findById(userId.getAsLong())
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId.getAsLong()));
		// The user's own tenant, not one an ADMIN views with X-KG-Tenant (ADR013).
		Tenant tenant = tenantRepository.findById(user.getTenantId())
				.orElseThrow(() -> new ResourceNotFoundException("Workspace not found: " + user.getTenantId()));
		// An admin hears that their account stays (removeMember); anyone else that a personal workspace is not left.
		if (tenant.getType() != TenantType.ORGANIZATION && !user.hasRole(Role.ADMIN)) {
			throw new TenantMemberRemovalConflictException(
					"A personal workspace cannot be left; delete your account instead.");
		}
		return removeMember(user, tenant, user.getId());
	}

	@Override
	public RemovedMember remove(Long userId) {
		Long callerId = requireTenantAdmin();
		Tenant tenant = requireOwnOrganization();
		// Another workspace's user looks like an unknown one (tenant isolation).
		User user = userRepository.findById(userId).filter(u -> Objects.equals(u.getTenantId(), tenant.getId()))
				.orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
		if (Objects.equals(user.getId(), callerId)) {
			throw new TenantMemberRemovalConflictException(
					"You cannot remove yourself. To leave the workspace, use Leave workspace in your profile.");
		}
		return removeMember(user, tenant, callerId);
	}

	@Override
	public Set<Long> usersWithTestAttempts() {
		return attemptRepository.findTestCreatorIdsWithAttempts(executionContext.tenantId());
	}

	/**
	 * The one way a member's account goes: the rules, then the sign-in, then the row.
	 *
	 * @param removedBy the user themselves when they leave, the tenant admin who removes them otherwise
	 */
	private RemovedMember removeMember(User user, Tenant tenant, Long removedBy) {
		boolean leaving = Objects.equals(user.getId(), removedBy);
		blocker(user).ifPresent(blocker -> {
			throw new TenantMemberRemovalConflictException(message(blocker, leaving));
		});

		User changedBy = leaving ? user : userRepository.findById(removedBy).orElse(null);
		log.info("Tenant {} - user {} {} ({})", tenant.getId(), user.getId(),
				leaving ? "leaves" : "is removed by user " + removedBy, tenant.getName());
		if (identityProvider.isEnabled()) {
			identityProvider.deleteUser(user.getExternalId());
		} else {
			log.warn("Identity provider not configured: the sign-in of user {} ({}) was not deleted", user.getId(),
					user.getExternalId());
		}
		boolean deleted = transactional.deleteUser(user.getId(), removedBy);
		log.info("Tenant {} - user {} is out; their content stays", tenant.getId(), user.getId());
		if (deleted && !leaving) {
			// They are emailed (KG-79); someone who leaves knows.
			eventPublisher.publishEvent(
					new AccessChangedEvent(AccessChange.REMOVED, List.of(user), tenant, null, changedBy));
		}
		return new RemovedMember(tenant.getId(), user.getId(), user.getExternalId());
	}

	/** @return what keeps the user's account, checked in their own tenant; empty when it may go */
	private Optional<Blocker> blocker(User user) {
		if (user.hasRole(Role.ADMIN)) {
			return Optional.of(Blocker.APPLICATION_ADMIN);
		}
		if (user.hasRole(Role.TENANT_ADMIN) && userRepository.findByTenantId(user.getTenantId()).stream()
				.noneMatch(other -> !Objects.equals(other.getId(), user.getId()) && other.isActive()
						&& other.hasRole(Role.TENANT_ADMIN))) {
			return Optional.of(Blocker.LAST_TENANT_ADMIN);
		}
		if (attemptRepository.findTestCreatorIdsWithAttempts(user.getTenantId()).contains(user.getId())) {
			return Optional.of(Blocker.TESTS_WITH_ATTEMPTS);
		}
		return Optional.empty();
	}

	/** The refusal, said to the user who leaves or to the tenant admin who removes them. */
	private static String message(Blocker blocker, boolean leaving) {
		return switch (blocker) {
		case APPLICATION_ADMIN -> leaving ? "An application admin cannot leave: an admin's account is never deleted."
				: "An application admin cannot be removed: an admin's account is never deleted.";
		case LAST_TENANT_ADMIN -> leaving
				? "You are the last admin of this workspace. Make someone else an admin first, or delete the workspace."
				: "The last admin of this workspace cannot be removed.";
		case TESTS_WITH_ATTEMPTS -> leaving
				? "You created tests that have attempts, so you cannot leave: their results would name someone who is gone."
				: "This user created tests that have attempts, so they cannot be removed.";
		};
	}

	/** @return the signed-in tenant admin's user id */
	private Long requireTenantAdmin() {
		Optional<Set<Role>> roles = rolesProvider.currentRoles();
		OptionalLong userId = executionContext.userId();
		if (roles.isEmpty() || userId.isEmpty()) {
			throw new PermissionDeniedException("Removing a user needs a signed-in user.");
		}
		if (!roles.get().contains(Role.TENANT_ADMIN)) {
			throw new PermissionDeniedException("Only an admin of this workspace can remove its users.");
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
