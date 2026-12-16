package com.knowgauge.core.model;

import java.time.Instant;
import java.util.Map;

import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.AuditObjectType;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** Who did what to which object (ADR024). Insert-only; kept for {@code kg.audit.retention}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class AuditEvent extends PersistedObject {

	private Instant occurredAt;

	/** {@code 0} for the system user. */
	private Long actorUserId;

	private AuditAction action;

	private AuditObjectType objectType;

	private Long objectId;

	/** The tenant it happened in; the object may belong to another one by now. */
	private Long tenantId;

	/** Only what changed, each as {@code from} and {@code to}; {@code null} for a deletion. */
	private Map<String, Object> details;
}
