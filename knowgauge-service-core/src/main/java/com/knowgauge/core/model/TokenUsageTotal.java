package com.knowgauge.core.model;

import java.math.BigDecimal;

/**
 * Tokens one user of a tenant used with one model in a period.
 *
 * @param userId               {@code null} for calls nobody is known to have caused
 * @param recordedCostUsd      cost of the calls priced when they were made
 * @param unpricedInputTokens  tokens of the calls without a recorded cost
 * @param unpricedOutputTokens tokens of the calls without a recorded cost
 */
public record TokenUsageTotal(Long userId, String model, long inputTokens, long outputTokens,
		BigDecimal recordedCostUsd, long unpricedInputTokens, long unpricedOutputTokens) {
}
