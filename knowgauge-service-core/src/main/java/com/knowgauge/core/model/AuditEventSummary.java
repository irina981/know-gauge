package com.knowgauge.core.model;

/**
 * An audit event with the names its ids stand for today, also of deleted users and tenants (ADR021).
 *
 * @param actorHidden whether the actor is not from the tenant whose log is read, so only that it was an application
 *                    admin may be shown; {@code actorName} is {@code null} then
 */
public record AuditEventSummary(AuditEvent event, String actorName, boolean actorDeleted, boolean actorHidden,
		String objectName, boolean objectDeleted, String tenantName, boolean tenantDeleted) {
}
