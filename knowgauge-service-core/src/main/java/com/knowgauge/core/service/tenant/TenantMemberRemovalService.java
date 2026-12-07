package com.knowgauge.core.service.tenant;

import java.util.Set;

/**
 * A member's account is deleted and they are out of their organization (ADR021): they leave it themselves (KG-77), or
 * a tenant admin removes them (KG-65). Both go the same way: the sign-in is deleted for good, the {@code users} row is
 * soft deleted, and everything they created stays in the organization.
 */
public interface TenantMemberRemovalService {

	/**
	 * The signed-in user leaves their organization.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException            without a signed-in user (security
	 *                                                                           mode {@code fixed})
	 * @throws com.knowgauge.core.exception.TenantMemberRemovalConflictException for a personal workspace, an
	 *                                                                           application admin, the last tenant
	 *                                                                           admin, or a user who created tests
	 *                                                                           that have attempts
	 */
	RemovedMember leave();

	/**
	 * A tenant admin removes a user of their own organization.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException            without a signed-in tenant admin
	 * @throws com.knowgauge.core.exception.TenantAccessDeniedException          when the workspace is not an
	 *                                                                           organization, or an admin views
	 *                                                                           another user's workspace
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException            for a user of another workspace or
	 *                                                                           an unknown id
	 * @throws com.knowgauge.core.exception.TenantMemberRemovalConflictException for the caller themselves, and as
	 *                                                                           for {@link #leave()}
	 */
	RemovedMember remove(Long userId);

	/** @return the ids of the current workspace's users who created tests that have attempts, and so stay */
	Set<Long> usersWithTestAttempts();

	/**
	 * @param tenantId    the organization the user is out of
	 * @param userId      the user
	 * @param userSubject the identity provider's subject of that user, whose tokens are no longer accepted
	 */
	record RemovedMember(Long tenantId, Long userId, String userSubject) {
	}
}
