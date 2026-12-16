package com.knowgauge.core.model;

import java.util.Map;

import com.knowgauge.core.model.enums.AuditObjectType;

/**
 * An object whose changes are written to the audit log (ADR024). It says itself what the log shows, so auditing needs to
 * know nothing about its class.
 */
public interface AuditedObject {

	Long getId();

	AuditObjectType auditObjectType();

	/** The tenant the object belongs to now. */
	Long auditTenantId();

	/** What the log shows of the object, by name, as it is now. Never content, names, emails, tokens or secrets. */
	Map<String, Object> auditValues();
}
