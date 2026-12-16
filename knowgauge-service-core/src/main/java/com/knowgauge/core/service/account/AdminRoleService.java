package com.knowgauge.core.service.account;

import com.knowgauge.core.service.account.UserActivationService.ChangedUser;

/**
 * Grants and revokes the application admin role ({@code ADMIN}, KG-72). Only the user of a personal workspace becomes
 * an admin: an admin's account is never deleted or deactivated, which would take an organization's member out of its
 * tenant admins' hands.
 */
public interface AdminRoleService {

	/**
	 * Makes a user an application admin. They keep their workspace and their role in it, and the workspace gets no
	 * limits (ADR014). Does nothing for an admin.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException  without a signed-in application admin
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException  for an unknown id
	 * @throws com.knowgauge.core.exception.AdminRoleConflictException for a user who is not in a personal workspace, or
	 *                                                                 a deactivated one
	 */
	ChangedUser grant(Long userId);

	/**
	 * Takes the role back, from an admin in any workspace. Their workspace keeps the limits it has. Does nothing for a
	 * user who is not an admin.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException  without a signed-in application admin
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException  for an unknown id
	 * @throws com.knowgauge.core.exception.AdminRoleConflictException for yourself, a default admin (their email is in
	 *                                                                 {@code kg.account.admin-emails}; never revoked)
	 *                                                                 or the last admin
	 */
	ChangedUser revoke(Long userId);
}
