package com.knowgauge.core.model;

import java.time.Instant;

import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.AuditObjectType;

/**
 * Filters of the audit log (ADR024). All optional: {@code from} (inclusive) and {@code to} (exclusive) keep the events of
 * a period; {@code actor} matches the name or email of who did it, {@code object} that of the user or the name of the
 * tenant it was done to, ignoring case; {@code tenantId} keeps the events of one tenant.
 */
public record AuditSearch(Instant from, Instant to, String actor, AuditAction action, AuditObjectType objectType,
		String object, Long tenantId) {

	/** The one property the log can be sorted by. */
	public static final String SORTABLE = "occurredAt";
}
