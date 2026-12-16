package com.knowgauge.core.service.audit;

import java.util.List;

import com.knowgauge.core.model.AuditEventSummary;

/** One line of the audit log: an event, its names and what changed, ready to show. */
public record AuditEntry(AuditEventSummary summary, List<Change> changes) {

	/**
	 * One changed value.
	 *
	 * @param name  the audited value, e.g. {@code role}, or a setting's key
	 * @param label the setting's label; {@code null} for other values and for a setting that no longer exists
	 * @param from  the old value; a tenant by name. {@code null} if there was none, or it may not be shown
	 * @param to    the new value, likewise
	 */
	public record Change(String name, String label, String from, String to) {
	}
}
