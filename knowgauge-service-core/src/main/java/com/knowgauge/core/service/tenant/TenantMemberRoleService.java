package com.knowgauge.core.service.tenant;

import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.Role;

/**
 * A tenant admin changes the role of a user of their own organization (KG-75, ADR016): every user has exactly one
 * workspace role (ADR017), set by the invitation and changed here afterwards. An application admin's {@code ADMIN}
 * role is kept, and never given here.
 */
public interface TenantMemberRoleService {

	/**
	 * @param role {@link Role#TENANT_ADMIN}, {@link Role#TENANT_USER} or {@link Role#TENANT_VIEWER}
	 * @return the user with their new roles
	 * @throws IllegalArgumentException                                       for any other role
	 * @throws com.knowgauge.core.exception.PermissionDeniedException         without a signed-in tenant admin
	 * @throws com.knowgauge.core.exception.TenantAccessDeniedException       when the workspace is not an
	 *                                                                        organization, or an admin views
	 *                                                                        another user's workspace
	 * @throws com.knowgauge.core.exception.ResourceNotFoundException         for a user of another workspace or an
	 *                                                                        unknown id
	 * @throws com.knowgauge.core.exception.TenantRoleChangeConflictException when the last tenant admin would lose
	 *                                                                        the role
	 */
	User changeRole(Long userId, Role role);
}
