package com.knowgauge.core.service.account;

import java.util.List;

import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AccessChange;
import com.knowgauge.core.model.enums.Role;

/**
 * Published when users' access changed (KG-79): inside the transaction that changes it, or after the last one when the
 * change takes several steps. Carries the rows as read before the change, because a deletion hides them.
 *
 * @param users     whose access changed
 * @param tenant    their workspace; {@code null} when the change is not about one
 * @param role      their role in it now; only for {@link AccessChange#ROLE_CHANGED}
 * @param changedBy who made the change; {@code null} if unknown
 */
public record AccessChangedEvent(AccessChange change, List<User> users, Tenant tenant, Role role, User changedBy) {
}
