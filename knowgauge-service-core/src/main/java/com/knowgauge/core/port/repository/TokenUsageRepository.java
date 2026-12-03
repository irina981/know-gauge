package com.knowgauge.core.port.repository;

import com.knowgauge.core.model.TokenUsage;

public interface TokenUsageRepository {

	/** Saves one AI call's tokens, in a transaction of its own. */
	void save(TokenUsage usage);
}
