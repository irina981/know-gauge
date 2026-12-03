package com.knowgauge.core.model;

import java.math.BigDecimal;
import java.time.Instant;

import com.knowgauge.core.model.enums.TokenUsagePurpose;

/**
 * Tokens of one AI call (ADR019). Kept when its test or document is deleted.
 *
 * @param userId  who caused the call; {@code null} when unknown
 * @param costUsd with the token prices of that moment; {@code null} when the model had none
 */
public record TokenUsage(Long tenantId, Long userId, Instant occurredAt, TokenUsagePurpose purpose, String model,
		long inputTokens, long outputTokens, BigDecimal costUsd, Long testId, Long documentId) {
}
