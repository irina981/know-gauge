package com.knowgauge.core.model;

import java.util.Set;

import com.knowgauge.core.model.enums.Role;

/**
 * Filters of the admin user list (KG-76). All optional: {@code text} matches the user's name or email, ignoring case;
 * {@code tenantId} keeps the users of one tenant; {@code role} keeps the users who have that role; {@code admin} keeps
 * only application admins ({@code true}) or only the others ({@code false}); {@code active} keeps only active users
 * ({@code true}) or only deactivated ones ({@code false}, KG-73).
 */
public record UserSearch(String text, Long tenantId, Role role, Boolean admin, Boolean active) {

	/** Properties the list can be sorted by. */
	public static final Set<String> SORTABLE = Set.of("name", "email", "tenant", "createdAt", "lastSeenAt", "tests",
			"usage");
}
