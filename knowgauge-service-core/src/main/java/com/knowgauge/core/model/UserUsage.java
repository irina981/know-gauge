package com.knowgauge.core.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * What one user did and used in their tenant in a period.
 *
 * @param tests             tests they created
 * @param questions         questions the AI wrote for the tests they created
 * @param submittedAttempts attempts participants submitted on the tests they created
 * @param llmCostUsd        {@code unpricedModels} not included
 */
public record UserUsage(Long userId, long tests, long questions, long submittedAttempts, long llmInputTokens,
		long llmOutputTokens, BigDecimal llmCostUsd, List<String> unpricedModels) {

	public static UserUsage none(Long userId) {
		return new UserUsage(userId, 0, 0, 0, 0, 0, BigDecimal.ZERO, List.of());
	}
}
