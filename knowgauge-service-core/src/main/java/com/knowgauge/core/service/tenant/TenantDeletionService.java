package com.knowgauge.core.service.tenant;

import java.util.List;

/**
 * Deletes a personal workspace or an organization for good (ADR021): its content, embeddings and stored files, and the
 * account of every user in it. Nothing is kept for undoing it. A shared library is never deleted.
 */
public interface TenantDeletionService {

	/**
	 * Deletes the signed-in user's own workspace, and with it their account and those of the other members.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException       unless the user owns the personal workspace,
	 *                                                                      is a {@code TENANT_ADMIN} of the
	 *                                                                      organization, or is an {@code ADMIN}
	 * @throws com.knowgauge.core.exception.TenantDeletionConflictException when an {@code ADMIN} owns it or is in it
	 */
	DeletedTenant deleteOwnTenant();

	/**
	 * Deletes any personal workspace or organization, for an {@code ADMIN}, with the accounts of the users in it.
	 *
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException       when there is no such workspace
	 * @throws com.knowgauge.core.exception.TenantDeletionConflictException for a library, or when an {@code ADMIN} owns
	 *                                                                      it or is in it
	 */
	DeletedTenant deleteTenant(Long tenantId);

	/**
	 * Deletes the personal workspace a user just left by joining another (ADR021, ADR015), with its content. Not an
	 * endpoint and not checked by role: the user has already moved. Nothing happens unless the tenant is personal, is
	 * owned by the user and has no users left; an organization the user left is kept.
	 *
	 * @return whether it was deleted
	 */
	boolean deleteLeftTenant(Long tenantId, Long userId);

	/**
	 * @param tenantId     the deleted tenant
	 * @param userSubjects the identity provider's subjects of the deleted users, whose tokens are no longer accepted
	 */
	record DeletedTenant(Long tenantId, List<String> userSubjects) {
	}
}
