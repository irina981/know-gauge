package com.knowgauge.core.service.usage;

import java.util.Map;

import com.knowgauge.core.model.UsageSummary;
import com.knowgauge.core.model.UserUsage;

/** What the current tenant holds and used this month. */
public interface UsageService {

	/** The current tenant's own content and its activity in the current calendar month (UTC), and the user's part. */
	UsageSummary currentMonth();

	/** What each user did and used in the tenant in the current calendar month (UTC), by user id; only users with any. */
	Map<Long, UserUsage> currentMonthByUser(Long tenantId);

	/**
	 * Before new AI work (test generation, question regeneration, ingestion): checks the current tenant's LLM tokens this month
	 * against the monthly limit (system setting). Work already running is not stopped, so one generation can go over.
	 *
	 * @throws com.knowgauge.core.exception.TokenLimitReachedException when the tenant used its allowance
	 */
	void requireTokensLeft();

	/**
	 * The same check for the tenant that pays for the work, when that may be another than the current one
	 * ({@link UsagePayer}).
	 *
	 * @throws com.knowgauge.core.exception.TokenLimitReachedException when the tenant used its allowance
	 */
	void requireTokensLeft(Long tenantId);
}
