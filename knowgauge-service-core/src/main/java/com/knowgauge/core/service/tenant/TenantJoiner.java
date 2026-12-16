package com.knowgauge.core.service.tenant;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.knowgauge.core.exception.TenantInvitationConflictException;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.TenantInvitation;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.TenantInvitationRepository;
import com.knowgauge.core.service.account.UserWriter;

import lombok.extern.slf4j.Slf4j;

/**
 * Puts a user into the workspace of an invitation (ADR015), inside the caller's transaction: the user's one tenant
 * becomes the invited one ({@code users.tenant_id}), their tenant roles are replaced by the invited role (an
 * {@link Role#ADMIN} stays one, and joins no organization), a personal workspace without an owner gets them as its owner, and the invitation is
 * marked accepted. A workspace the user had before has no users any more; after the commit
 * {@link TenantMembershipServiceImpl} deletes it if it was their personal one (ADR021).
 */
@Slf4j
@Component
public class TenantJoiner {

	private static final Set<Role> TENANT_ROLES = EnumSet.of(Role.TENANT_ADMIN, Role.TENANT_USER, Role.TENANT_VIEWER);

	private final UserWriter userWriter;
	private final TenantRepository tenantRepository;
	private final TenantInvitationRepository invitationRepository;

	public TenantJoiner(UserWriter userWriter, TenantRepository tenantRepository,
			TenantInvitationRepository invitationRepository) {
		this.userWriter = userWriter;
		this.tenantRepository = tenantRepository;
		this.invitationRepository = invitationRepository;
	}

	/**
	 * @param user a stored user, or a new one (no id) that is saved here
	 * @return the saved user, now in the invited workspace
	 * @throws TenantInvitationConflictException when the workspace is a library or a personal one with another owner, or
	 *                                           an {@code ADMIN} would join an organization (KG-72)
	 */
	public User join(User user, TenantInvitation invitation, Tenant tenant, Instant now) {
		if (tenant.getType() == TenantType.LIBRARY) {
			throw new TenantInvitationConflictException("A shared library has no members.");
		}
		// An admin's account is never deleted or deactivated, so its tenant admins could not manage them (KG-72).
		if (tenant.getType() == TenantType.ORGANIZATION && user.hasRole(Role.ADMIN)) {
			throw new TenantInvitationConflictException("An application admin cannot join an organization.");
		}
		boolean personal = tenant.getType() == TenantType.PERSONAL;
		if (personal && tenant.getOwnerUserId() != null && !tenant.getOwnerUserId().equals(user.getId())) {
			throw new TenantInvitationConflictException(
					"The personal workspace " + tenant.getName() + " already belongs to someone else.");
		}
		Long previousTenantId = user.getTenantId();
		Set<Role> roles = EnumSet.noneOf(Role.class);
		if (user.getRoles() != null) {
			roles.addAll(user.getRoles());
		}
		roles.removeAll(TENANT_ROLES);
		roles.add(invitation.getRole());
		User saved;
		if (user.isNew()) {
			user.setRoles(roles);
			user.setTenantId(tenant.getId());
			saved = userWriter.create(user);
		} else {
			saved = userWriter.move(user, tenant.getId(), roles);
		}

		if (personal && tenant.getOwnerUserId() == null) {
			tenant.setOwnerUserId(saved.getId());
			tenantRepository.save(tenant);
		}
		invitation.setAcceptedAt(now);
		invitation.setAcceptedUserId(saved.getId());
		invitationRepository.save(invitation);
		log.info("User {} joined tenant {} as {} through invitation {} (tenant before: {})", saved.getId(),
				tenant.getId(), invitation.getRole(), invitation.getId(), previousTenantId);
		return saved;
	}
}
