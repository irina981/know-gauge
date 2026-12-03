package com.knowgauge.core.model.enums;

/** What an AI call was for. */
public enum TokenUsagePurpose {
	TEST_GENERATION,
	REGENERATION,
	VERIFICATION,
	EMBEDDING;

	public static TokenUsagePurpose of(GenerationRunPurpose purpose) {
		return valueOf(purpose.name());
	}
}
