package com.knowgauge.core.port.repository;

import java.time.Instant;
import java.util.List;

import com.knowgauge.core.model.TokenUsageTotal;
import com.knowgauge.core.model.UsageSummary;
import com.knowgauge.core.model.UserActivity;

/** Aggregate counts over a tenant's content and activity. */
public interface UsageRepository {

	/**
	 * @param tenantId the tenant whose own content is counted
	 * @param from     start of the activity period, inclusive
	 * @param to       end of the activity period, exclusive
	 */
	UsageSummary summarize(Long tenantId, Instant from, Instant to);

	/** Tokens of the tenant's AI calls in the period (token_usage), per user and model. */
	List<TokenUsageTotal> tokens(Long tenantId, Instant from, Instant to);

	/** Tests of the tenant and what came of them in the period, per creator; only users with any. */
	List<UserActivity> activityByUser(Long tenantId, Instant from, Instant to);

	/** Every model name recorded for an AI call, across all tenants, by name. */
	List<String> findUsedModels();
}
