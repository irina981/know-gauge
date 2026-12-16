package com.knowgauge.core.service.usage;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.TokenLimitReachedException;
import com.knowgauge.core.model.TokenPrice;
import com.knowgauge.core.model.TokenUsageTotal;
import com.knowgauge.core.model.UsageSummary;
import com.knowgauge.core.model.UserActivity;
import com.knowgauge.core.model.UserUsage;
import com.knowgauge.core.port.repository.TokenPriceRepository;
import com.knowgauge.core.port.repository.UsageRepository;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.model.TenantLimits;

@Slf4j
@Service
public class UsageServiceImpl implements UsageService {

	private final UsageRepository usageRepository;
	private final TokenPriceRepository tokenPriceRepository;
	private final TenantSettingsService tenantSettings;
	private final ExecutionContext executionContext;
	private final Clock clock;

	@Autowired
	public UsageServiceImpl(UsageRepository usageRepository, TokenPriceRepository tokenPriceRepository,
			TenantSettingsService tenantSettings, ExecutionContext executionContext) {
		this(usageRepository, tokenPriceRepository, tenantSettings, executionContext, Clock.systemUTC());
	}

	UsageServiceImpl(UsageRepository usageRepository, TokenPriceRepository tokenPriceRepository,
			TenantSettingsService tenantSettings, ExecutionContext executionContext, Clock clock) {
		this.usageRepository = usageRepository;
		this.tokenPriceRepository = tokenPriceRepository;
		this.tenantSettings = tenantSettings;
		this.executionContext = executionContext;
		this.clock = clock;
	}

	@Override
	@Transactional(readOnly = true)
	public void requireTokensLeft() {
		requireTokensLeft(executionContext.tenantId());
	}

	@Override
	@Transactional(readOnly = true)
	public void requireTokensLeft(Long tenantId) {
		Optional<Long> limit = Optional.ofNullable(tenantSettings.limits(tenantId).monthlyTokens());
		if (limit.isEmpty()) {
			return;
		}
		Instant[] month = currentMonthRange();
		long used = usageRepository.tokens(tenantId, month[0], month[1]).stream()
				.mapToLong(u -> u.inputTokens() + u.outputTokens()).sum();
		if (used >= limit.get()) {
			log.info("Tenant {} reached its monthly token limit: {} of {} tokens used", tenantId, used, limit.get());
			throw new TokenLimitReachedException(String.format(Locale.ROOT,
					"Your workspace used its %,d AI tokens for this month (%,d used). New tests, regenerations and document"
							+ " processing are possible again on the first day of next month (UTC).",
					limit.get(), used));
		}
	}

	/** Start (inclusive) and end (exclusive) of the current calendar month, UTC. */
	private Instant[] currentMonthRange() {
		UsagePeriod month = UsagePeriod.currentMonth(clock);
		return new Instant[] { month.from(), month.to() };
	}

	@Override
	@Transactional(readOnly = true)
	public UsageSummary currentMonth() {
		Instant[] month = currentMonthRange();
		Instant from = month[0];
		Instant to = month[1];
		Long tenantId = executionContext.tenantId();
		TokenPricing.Cost cost = TokenPricing.total(usageRepository.tokens(tenantId, from, to),
				tokenPriceRepository.findAll());
		OptionalLong userId = executionContext.userId();
		UserUsage mine = userId.isEmpty() ? null
				: currentMonthByUser(tenantId).getOrDefault(userId.getAsLong(), UserUsage.none(userId.getAsLong()));
		TenantLimits limits = tenantSettings.limits(tenantId);
		return usageRepository.summarize(tenantId, from, to).toBuilder().llmCostUsd(cost.costUsd())
				.unpricedModels(cost.unpricedModels()).llmTokenLimit(limits.monthlyTokens())
				.storageLimitBytes(limits.storageBytes()).mine(mine)
				.build();
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, UserUsage> currentMonthByUser(Long tenantId) {
		Instant[] month = currentMonthRange();
		List<TokenPrice> prices = tokenPriceRepository.findAll();
		Map<Long, List<TokenUsageTotal>> tokens = usageRepository.tokens(tenantId, month[0], month[1]).stream()
				.filter(t -> t.userId() != null).collect(Collectors.groupingBy(TokenUsageTotal::userId));
		Map<Long, UserActivity> activity = usageRepository.activityByUser(tenantId, month[0], month[1]).stream()
				.filter(a -> a.userId() != null).collect(Collectors.toMap(UserActivity::userId, Function.identity()));
		Set<Long> userIds = new HashSet<>(tokens.keySet());
		userIds.addAll(activity.keySet());
		Map<Long, UserUsage> usage = new HashMap<>();
		for (Long userId : userIds) {
			List<TokenUsageTotal> used = tokens.getOrDefault(userId, List.of());
			UserActivity did = activity.getOrDefault(userId, new UserActivity(userId, 0, 0, 0));
			TokenPricing.Cost cost = TokenPricing.total(used, prices);
			usage.put(userId, new UserUsage(userId, did.tests(), did.questions(), did.submittedAttempts(),
					used.stream().mapToLong(TokenUsageTotal::inputTokens).sum(),
					used.stream().mapToLong(TokenUsageTotal::outputTokens).sum(), cost.costUsd(),
					cost.unpricedModels()));
		}
		return usage;
	}
}
