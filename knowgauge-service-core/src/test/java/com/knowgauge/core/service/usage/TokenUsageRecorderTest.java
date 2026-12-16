package com.knowgauge.core.service.usage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.OptionalLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.Document;
import com.knowgauge.core.model.TokenPrice;
import com.knowgauge.core.model.TokenUsage;
import com.knowgauge.core.model.TokenUsageTotal;
import com.knowgauge.core.model.enums.TokenUsagePurpose;
import com.knowgauge.core.port.repository.TokenPriceRepository;
import com.knowgauge.core.port.repository.TokenUsageRepository;

/** Every AI call's tokens are kept (ADR019). */
class TokenUsageRecorderTest {

	private final TokenUsageRepository repository = mock(TokenUsageRepository.class);
	private final TokenPriceRepository prices = mock(TokenPriceRepository.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private final TokenUsageRecorder recorder = new TokenUsageRecorder(repository, prices, context);

	@BeforeEach
	void setUp() {
		when(context.tenantId()).thenReturn(7L);
		when(context.userId()).thenReturn(OptionalLong.of(3));
		when(prices.findAll()).thenReturn(List.of(TokenPrice.builder().model("gpt-4.1")
				.inputUsdPerMillion(new BigDecimal("2")).outputUsdPerMillion(new BigDecimal("8")).build()));
	}

	private TokenUsage saved() {
		ArgumentCaptor<TokenUsage> usage = ArgumentCaptor.forClass(TokenUsage.class);
		verify(repository).save(usage.capture());
		return usage.getValue();
	}

	@Test
	void keepsTheCallWithItsUserAndCost() {
		recorder.record(7L, TokenUsagePurpose.VERIFICATION, "gpt-4.1-2025-04-14", 1_000, 500, 42L);

		TokenUsage usage = saved();
		assertThat(usage.userId()).isEqualTo(3L);
		assertThat(usage.testId()).isEqualTo(42L);
		assertThat(usage.costUsd()).isEqualByComparingTo("0.006");
	}

	@Test
	void aJobsEmbeddingCountsForTheUploader() {
		when(context.userId()).thenReturn(OptionalLong.of(ExecutionContext.SYSTEM_USER_ID));

		recorder.recordDocumentEmbedding(7L, "text-embedding-3-small", 900, document(7L, 11L));

		TokenUsage usage = saved();
		assertThat(usage.userId()).isEqualTo(11L);
		assertThat(usage.tenantId()).isEqualTo(7L);
		assertThat(usage.costUsd()).isNull();
	}

	@Test
	void aLibraryDocumentIsPaidByTheGivenTenant() {
		recorder.recordDocumentEmbedding(7L, "text-embedding-3-small", 900, document(1L, 11L));

		TokenUsage usage = saved();
		assertThat(usage.tenantId()).isEqualTo(7L);
		assertThat(usage.contentTenantId()).isEqualTo(1L);
		assertThat(usage.userId()).isEqualTo(3L);
		assertThat(usage.documentId()).isEqualTo(5L);
	}

	@Test
	void aCallNobodyPaysForIsKept() {
		when(context.userId()).thenReturn(OptionalLong.of(ExecutionContext.SYSTEM_USER_ID));

		recorder.recordDocumentEmbedding(null, "gpt-4.1", 1_000, document(1L, ExecutionContext.SYSTEM_USER_ID));

		TokenUsage usage = saved();
		assertThat(usage.tenantId()).isNull();
		assertThat(usage.userId()).isNull();
		assertThat(usage.contentTenantId()).isEqualTo(1L);
		assertThat(usage.costUsd()).isEqualByComparingTo("0.002");
	}

	@Test
	void aFocusTextIsPaidByTheCurrentTenant() {
		recorder.recordEmbedding("text-embedding-3-small", 12);

		assertThat(saved().tenantId()).isEqualTo(7L);
	}

	private static Document document(Long tenantId, Long createdBy) {
		return Document.builder().id(5L).tenantId(tenantId).createdBy(createdBy).build();
	}

	@Test
	void callsWithoutTokensAreNotKept() {
		recorder.record(7L, TokenUsagePurpose.TEST_GENERATION, "gpt-4.1", null, null, 42L);

		verify(repository, never()).save(any());
	}

	@Test
	void callsWithoutARecordedCostArePricedWithTodaysPrice() {
		TokenPricing.Cost cost = TokenPricing.total(
				List.of(new TokenUsageTotal(3L, "gpt-4.1", 2_000, 1_000, new BigDecimal("0.01"), 1_000, 500),
						new TokenUsageTotal(3L, null, 5, 5, BigDecimal.ZERO, 5, 5)),
				prices.findAll());

		assertThat(cost.costUsd()).isEqualByComparingTo("0.016");
		assertThat(cost.unpricedModels()).containsExactly("unknown");
	}
}
