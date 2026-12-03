package com.knowgauge.contract.dto;

import java.math.BigDecimal;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "What one user did and used in their tenant in the current calendar month (UTC)")
public record UserUsageDto(
		@Schema(description = "Tests the user created") long tests,
		@Schema(description = "Questions the AI wrote for the user's tests") long questions,
		@Schema(description = "Attempts participants submitted on the user's tests") long submittedAttempts,
		@Schema(description = "Input tokens of the user's AI calls, embeddings included") long llmInputTokens,
		@Schema(description = "Output tokens of the user's AI calls") long llmOutputTokens,
		@Schema(description = "What they cost in US dollars; models in unpricedModels not included") BigDecimal llmCostUsd,
		@Schema(description = "Models the user used that have no token price yet") List<String> unpricedModels) {
}
