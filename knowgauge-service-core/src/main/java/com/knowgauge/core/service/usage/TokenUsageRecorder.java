package com.knowgauge.core.service.usage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;

import org.springframework.stereotype.Component;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.TokenUsage;
import com.knowgauge.core.model.enums.TokenUsagePurpose;
import com.knowgauge.core.port.repository.TokenPriceRepository;
import com.knowgauge.core.port.repository.TokenUsageRepository;

/**
 * Writes the tokens of each AI call right after it (ADR019), so they count even when the work fails later or its test
 * is deleted.
 */
@Component
public class TokenUsageRecorder {

	private final TokenUsageRepository repository;
	private final TokenPriceRepository prices;
	private final ExecutionContext executionContext;

	public TokenUsageRecorder(TokenUsageRepository repository, TokenPriceRepository prices,
			ExecutionContext executionContext) {
		this.repository = repository;
		this.prices = prices;
		this.executionContext = executionContext;
	}

	/** A call of the current user in the given tenant; calls without tokens are not written. */
	public void record(Long tenantId, TokenUsagePurpose purpose, String model, Integer inputTokens,
			Integer outputTokens, Long testId) {
		save(tenantId, currentUserId(), purpose, model, inputTokens, outputTokens, testId, null);
	}

	/**
	 * Embedding a text in the current tenant.
	 *
	 * @param documentId the embedded document; {@code null} for a focus text
	 * @param uploadedBy counts as the user when a job does the work
	 */
	public void recordEmbedding(String model, int tokens, Long documentId, Long uploadedBy) {
		Long userId = currentUserId();
		save(executionContext.tenantId(), userId != null ? userId : personOrNull(uploadedBy),
				TokenUsagePurpose.EMBEDDING, model, tokens, 0, null, documentId);
	}

	private void save(Long tenantId, Long userId, TokenUsagePurpose purpose, String model, Integer inputTokens,
			Integer outputTokens, Long testId, Long documentId) {
		long input = inputTokens == null ? 0 : inputTokens;
		long output = outputTokens == null ? 0 : outputTokens;
		if (input + output == 0) {
			return;
		}
		Optional<BigDecimal> cost = TokenPricing.cost(model, input, output, prices.findAll());
		repository.save(new TokenUsage(tenantId, userId, Instant.now(), purpose, model, input, output,
				cost.orElse(null), testId, documentId));
	}

	private Long currentUserId() {
		OptionalLong userId = executionContext.userId();
		return userId.isPresent() ? personOrNull(userId.getAsLong()) : null;
	}

	/** The system user is nobody. */
	private static Long personOrNull(Long userId) {
		return userId == null || userId == ExecutionContext.SYSTEM_USER_ID ? null : userId;
	}
}
