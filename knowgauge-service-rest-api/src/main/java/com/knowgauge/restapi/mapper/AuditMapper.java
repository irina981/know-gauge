package com.knowgauge.restapi.mapper;

import java.time.Instant;

import org.springframework.stereotype.Component;

import com.knowgauge.contract.dto.AuditChangeDto;
import com.knowgauge.contract.dto.AuditEventDto;
import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.AuditEvent;
import com.knowgauge.core.model.AuditEventSummary;
import com.knowgauge.core.model.AuditSearch;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.AuditObjectType;
import com.knowgauge.core.service.audit.AuditEntry;
import com.knowgauge.restapi.util.EnumParser;

/** The audit log's filters and lines (ADR024). Written by hand: who the actor is depends on several values. */
@Component
public class AuditMapper {

	public AuditSearch toSearch(Instant from, Instant to, String actor, String action, String objectType, String object,
			Long tenantId) {
		return new AuditSearch(from, to, actor, EnumParser.parse(AuditAction.class, action),
				EnumParser.parse(AuditObjectType.class, objectType), object, tenantId);
	}

	public AuditEventDto toDto(AuditEntry entry) {
		AuditEventSummary summary = entry.summary();
		AuditEvent event = summary.event();
		boolean system = event.getActorUserId() == ExecutionContext.SYSTEM_USER_ID;
		boolean named = !system && !summary.actorHidden();
		return new AuditEventDto(event.getId(), event.getOccurredAt(),
				named ? "USER" : system ? "SYSTEM" : "ADMINISTRATOR", named ? event.getActorUserId() : null,
				named ? summary.actorName() : null, named && summary.actorDeleted(), event.getAction().name(),
				event.getObjectType().name(), event.getObjectId(), summary.objectName(), summary.objectDeleted(),
				event.getTenantId(), summary.tenantName(), summary.tenantDeleted(), entry.changes().stream()
						.map(c -> new AuditChangeDto(c.name(), c.label(), c.from(), c.to())).toList());
	}
}
