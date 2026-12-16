package com.knowgauge.core.model;

import java.time.Instant;
import java.util.Set;

import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.model.enums.UserStatus;

/**
 * A user as the admin user list shows them (KG-76): their one tenant, their roles (ADR012), when they first signed in
 * and were last seen, the tests they created and the LLM tokens of their calls this month, and their status (KG-73).
 *
 * @param defaultAdmin an ADMIN listed in kg.account.admin-emails, whose role is never revoked (KG-72)
 */
public record UserSummary(Long userId, String email, String displayName, Long tenantId, String tenantName,
		TenantType tenantType, Set<Role> roles, Instant createdAt, Instant lastSeenAt, long testsThisMonth,
		long tokensThisMonth, UserStatus status, boolean defaultAdmin) {

	public UserSummary {
		roles = roles == null ? Set.of() : Set.copyOf(roles);
	}

	/** For the repository query, which selects the roles separately and does not know the default admins. */
	public UserSummary(Long userId, String email, String displayName, Long tenantId, String tenantName,
			TenantType tenantType, Instant createdAt, Instant lastSeenAt, long testsThisMonth, long tokensThisMonth,
			UserStatus status) {
		this(userId, email, displayName, tenantId, tenantName, tenantType, Set.of(), createdAt, lastSeenAt,
				testsThisMonth, tokensThisMonth, status, false);
	}

	public UserSummary withRoles(Set<Role> roles) {
		return new UserSummary(userId, email, displayName, tenantId, tenantName, tenantType, roles, createdAt,
				lastSeenAt, testsThisMonth, tokensThisMonth, status, defaultAdmin);
	}

	public UserSummary withDefaultAdmin(boolean defaultAdmin) {
		return new UserSummary(userId, email, displayName, tenantId, tenantName, tenantType, roles, createdAt,
				lastSeenAt, testsThisMonth, tokensThisMonth, status, defaultAdmin);
	}
}
