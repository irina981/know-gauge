package com.knowgauge.core.service.audit;

import java.util.LinkedHashMap;
import java.util.Map;

import com.knowgauge.core.model.AuditedObject;

/** A copy of what an {@link AuditedObject} said about itself at one moment. */
record AuditState(Long tenantId, Map<String, Object> values) {

	static AuditState of(AuditedObject object) {
		return new AuditState(object.auditTenantId(), new LinkedHashMap<>(object.auditValues()));
	}
}
