package com.knowgauge.infra.repository.jpa.entity;

import java.time.Instant;
import java.util.Map;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Type;

import com.knowgauge.core.model.enums.AuditAction;
import com.knowgauge.core.model.enums.AuditObjectType;

import io.hypersistence.utils.hibernate.type.json.JsonType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** Insert-only audit event (ADR024). */
@Entity
@Immutable
@Table(name = "audit_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class AuditEventEntity extends PersistedEntity {

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(name = "actor_user_id", nullable = false)
	private Long actorUserId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private AuditAction action;

	@Enumerated(EnumType.STRING)
	@Column(name = "object_type", nullable = false, length = 30)
	private AuditObjectType objectType;

	@Column(name = "object_id", nullable = false)
	private Long objectId;

	@Column(name = "tenant_id")
	private Long tenantId;

	@Column(columnDefinition = "jsonb")
	@Type(JsonType.class)
	private Map<String, Object> details;
}
