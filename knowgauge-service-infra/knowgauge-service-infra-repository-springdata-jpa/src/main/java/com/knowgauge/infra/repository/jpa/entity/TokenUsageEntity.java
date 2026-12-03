package com.knowgauge.infra.repository.jpa.entity;

import java.math.BigDecimal;
import java.time.Instant;

import com.knowgauge.core.model.enums.TokenUsagePurpose;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Insert-only (ADR019). */
@Entity
@Table(name = "token_usage")
@Getter
@Setter
@NoArgsConstructor
public class TokenUsageEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "tenant_id", nullable = false)
	private Long tenantId;

	@Column(name = "user_id")
	private Long userId;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private TokenUsagePurpose purpose;

	@Column(length = 100)
	private String model;

	@Column(name = "input_tokens", nullable = false)
	private long inputTokens;

	@Column(name = "output_tokens", nullable = false)
	private long outputTokens;

	@Column(name = "cost_usd", precision = 16, scale = 8)
	private BigDecimal costUsd;

	@Column(name = "test_id")
	private Long testId;

	@Column(name = "document_id")
	private Long documentId;
}
