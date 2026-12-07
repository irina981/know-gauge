package com.knowgauge.core.service.account;

/**
 * Takes a user's access away for a while and gives it back (KG-73). A deactivated user keeps their account, roles and
 * everything they created; their requests are refused and their sign-in is disabled at the identity provider (never
 * deleted), so reactivating them restores the same account.
 * <p>
 * A tenant admin does it for the users of their own organization; an application admin for the user of a personal
 * workspace. Never for yourself or an application admin, and an organization keeps an active tenant admin.
 */
public interface UserActivationService {

	/**
	 * @throws com.knowgauge.core.exception.PermissionDeniedException        without a signed-in tenant admin
	 * @throws com.knowgauge.core.exception.TenantAccessDeniedException      when the workspace is not an organization,
	 *                                                                       or an admin views another user's workspace
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException        for a user of another workspace or an
	 *                                                                       unknown id
	 * @throws com.knowgauge.core.exception.UserActivationConflictException  for yourself, an application admin or the
	 *                                                                       last active tenant admin
	 * @throws com.knowgauge.core.exception.IdentityProviderException       when the sign-in could not be disabled;
	 *                                                                       the user stays active
	 */
	ChangedUser deactivateInOwnTenant(Long userId);

	/** Reactivates a user of the caller's own organization; the same refusals, but any user may be reactivated. */
	ChangedUser activateInOwnTenant(Long userId);

	/**
	 * An application admin deactivates the user of a personal workspace.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException       without a signed-in application admin
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException       for an unknown id
	 * @throws com.knowgauge.core.exception.UserActivationConflictException for yourself, an application admin, or a
	 *                                                                      user who is not in a personal workspace
	 */
	ChangedUser deactivatePersonal(Long userId);

	/** An application admin reactivates the user of a personal workspace; the same refusals. */
	ChangedUser activatePersonal(Long userId);

	/**
	 * @param userId      the user
	 * @param userSubject the identity provider's subject of the user, whose cached account must be forgotten
	 */
	record ChangedUser(Long userId, String userSubject) {
	}
}
