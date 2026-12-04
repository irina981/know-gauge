package com.knowgauge.core.service.tenant;

import java.util.List;

/**
 * Deletes a personal workspace for good (ADR021): its content, embeddings and stored files, and the account of the user
 * in it. Nothing is kept for undoing it. Organizations cannot be deleted yet; a shared library never.
 */
public interface TenantDeletionService {

	/**
	 * Deletes the signed-in user's own personal workspace, and with it their account.
	 *
	 * @throws com.knowgauge.core.exception.PermissionDeniedException       unless the user owns the workspace (or is
	 *                                                                      an {@code ADMIN})
	 * @throws com.knowgauge.core.exception.TenantDeletionConflictException for an organization
	 */
	DeletedTenant deleteOwnTenant();

	/**
	 * Deletes any personal workspace, for an {@code ADMIN}, with the account of the user in it, if any.
	 *
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException       when there is no such workspace
	 * @throws com.knowgauge.core.exception.TenantDeletionConflictException for an organization or a library
	 */
	DeletedTenant deleteTenant(Long tenantId);

	/**
	 * @param tenantId     the deleted tenant
	 * @param userSubjects the identity provider's subjects of the deleted users, whose tokens are no longer accepted
	 */
	record DeletedTenant(Long tenantId, List<String> userSubjects) {
	}
}
