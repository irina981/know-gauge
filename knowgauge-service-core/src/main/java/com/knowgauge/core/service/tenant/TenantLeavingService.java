package com.knowgauge.core.service.tenant;

/**
 * A member leaves their organization (KG-77, ADR021): their account is deleted (the sign-in for good, the
 * {@code users} row soft deleted), and everything they created stays in the organization.
 */
public interface TenantLeavingService {

	/**
	 * The signed-in user leaves their organization.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException      without a signed-in user (security mode
	 *                                                                     {@code fixed})
	 * @throws com.knowgauge.core.exception.TenantLeavingConflictException when the workspace is not an organization,
	 *                                                                     the user is its last tenant admin, or the
	 *                                                                     user is an application admin
	 */
	LeftTenant leave();

	/**
	 * @param tenantId    the organization left
	 * @param userId      the user who left
	 * @param userSubject the identity provider's subject of that user, whose tokens are no longer accepted
	 */
	record LeftTenant(Long tenantId, Long userId, String userSubject) {
	}
}
