package com.knowgauge.core.model;

import java.util.Map;
import java.util.TreeMap;

import com.knowgauge.core.model.enums.AuditObjectType;

/** A tenant's own settings (limits and configuration) by key; a key that is missing has the system value (ADR014). */
public record TenantSettings(Long tenantId, Map<String, String> values) implements AuditedObject {

	/** In the audit log they belong to the tenant. */
	@Override
	public Long getId() {
		return tenantId;
	}

	@Override
	public AuditObjectType auditObjectType() {
		return AuditObjectType.TENANT;
	}

	@Override
	public Long auditTenantId() {
		return tenantId;
	}

	@Override
	public Map<String, Object> auditValues() {
		return new TreeMap<>(values);
	}
}
