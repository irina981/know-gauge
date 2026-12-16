package com.knowgauge.core.service.audit;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.AuditEvent;
import com.knowgauge.core.model.AuditedObject;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.repository.AuditEventRepository;
import com.knowgauge.core.port.repository.TenantRepository;

/** Turns what happened to an object into audit events (ADR024), in the caller's transaction. */
@Component
public class AuditEventWriter {

	private final AuditEventRepository repository;
	private final TenantRepository tenantRepository;
	private final ExecutionContext executionContext;

	public AuditEventWriter(AuditEventRepository repository, TenantRepository tenantRepository,
			ExecutionContext executionContext) {
		this.repository = repository;
		this.tenantRepository = tenantRepository;
		this.executionContext = executionContext;
	}

	/**
	 * @param object the object as it is now
	 * @param before its state before; {@code null} when it was created. An update without a difference writes nothing.
	 */
	void write(AuditAction action, AuditedObject object, AuditState before) {
		if (action == AuditAction.DELETE) {
			repository.appendAll(List.of(event(action, object, before.tenantId(), null)));
			return;
		}
		AuditState after = AuditState.of(object);
		Map<String, Object> changes = changes(before == null ? Map.of() : before.values(), after.values());
		if (action == AuditAction.UPDATE && changes.isEmpty()) {
			return;
		}
		List<AuditEvent> events = new ArrayList<>();
		if (before != null && leftOrganization(before, after)) {
			// Its admins see only their own tenant's events; the user's role elsewhere is not theirs to know.
			events.add(event(action, object, before.tenantId(),
					Map.of(User.AUDIT_TENANT, changes.get(User.AUDIT_TENANT))));
		}
		events.add(event(action, object, after.tenantId(), changes));
		repository.appendAll(events);
	}

	/** A personal workspace someone leaves is deleted (ADR021), so only an organization gets an event of its own. */
	private boolean leftOrganization(AuditState before, AuditState after) {
		return before.tenantId() != null && !Objects.equals(before.tenantId(), after.tenantId())
				&& tenantRepository.findById(before.tenantId())
						.filter(tenant -> tenant.getType() == TenantType.ORGANIZATION).isPresent();
	}

	/** Each value that differs, as {@code from} and {@code to}; a value that was or is not there is {@code null}. */
	private static Map<String, Object> changes(Map<String, Object> before, Map<String, Object> after) {
		Set<String> names = new LinkedHashSet<>(before.keySet());
		names.addAll(after.keySet());
		Map<String, Object> changes = new LinkedHashMap<>();
		for (String name : names) {
			if (!Objects.equals(before.get(name), after.get(name))) {
				Map<String, Object> change = new LinkedHashMap<>();
				change.put("from", before.get(name));
				change.put("to", after.get(name));
				changes.put(name, change);
			}
		}
		return changes;
	}

	private AuditEvent event(AuditAction action, AuditedObject object, Long tenantId, Map<String, Object> details) {
		return AuditEvent.builder().occurredAt(Instant.now())
				.actorUserId(executionContext.userId().orElse(ExecutionContext.SYSTEM_USER_ID)).action(action)
				.objectType(object.auditObjectType()).objectId(object.getId()).tenantId(tenantId).details(details)
				.build();
	}
}
