package com.knowgauge.core.service.usage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.TokenLimitReachedException;
import com.knowgauge.core.model.TokenUsageTotal;
import com.knowgauge.core.model.UserActivity;
import com.knowgauge.core.model.UserUsage;
import com.knowgauge.core.port.repository.TokenPriceRepository;
import com.knowgauge.core.port.repository.UsageRepository;
import com.knowgauge.core.model.TenantLimits;
import com.knowgauge.core.service.settings.TenantSettingsService;

class UsageServiceImplTest {

	private static final long TENANT = 7L;
	private static final Instant NOV_1 = Instant.parse("2026-11-01T00:00:00Z");
	private static final Instant DEC_1 = Instant.parse("2026-12-01T00:00:00Z");

	private final UsageRepository usageRepository = mock(UsageRepository.class);
	private final TenantSettingsService settings = mock(TenantSettingsService.class);
	private final ExecutionContext ctx = mock(ExecutionContext.class);
	private UsageServiceImpl service;

	@BeforeEach
	void setUp() {
		when(ctx.tenantId()).thenReturn(TENANT);
		service = new UsageServiceImpl(usageRepository, mock(TokenPriceRepository.class), settings, ctx,
				Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC));
	}

	@Test
	void withoutALimitNothingIsCounted() {
		when(settings.limits(TENANT)).thenReturn(TenantLimits.NONE);

		assertThatCode(service::requireTokensLeft).doesNotThrowAnyException();
		verify(usageRepository, never()).tokens(any(), any(), any());
	}

	@Test
	void belowTheLimitWorkMayStart() {
		when(settings.limits(TENANT)).thenReturn(new TenantLimits(1_000L, null, null, null, null, null));
		when(usageRepository.tokens(eq(TENANT), eq(NOV_1), eq(DEC_1)))
				.thenReturn(List.of(tokens(1L, "gpt-4.1", 600, 399)));

		assertThatCode(service::requireTokensLeft).doesNotThrowAnyException();
	}

	@Test
	void atTheLimitNewWorkIsRefused() {
		when(settings.limits(TENANT)).thenReturn(new TenantLimits(1_000L, null, null, null, null, null));
		when(usageRepository.tokens(eq(TENANT), eq(NOV_1), eq(DEC_1)))
				.thenReturn(List.of(tokens(1L, "gpt-4.1", 600, 300), tokens(null, "gpt-5", 50, 50)));

		assertThatThrownBy(service::requireTokensLeft).isInstanceOf(TokenLimitReachedException.class)
				.hasMessageContaining("1,000 AI tokens");
	}

	@Test
	void theLimitOfAnotherPayingTenantIsChecked() {
		when(settings.limits(8L)).thenReturn(new TenantLimits(100L, null, null, null, null, null));
		when(usageRepository.tokens(8L, NOV_1, DEC_1)).thenReturn(List.of(tokens(1L, "gpt-4.1", 100, 0)));

		assertThatThrownBy(() -> service.requireTokensLeft(8L)).isInstanceOf(TokenLimitReachedException.class);
		verify(settings, never()).limits(TENANT);
	}

	@Test
	void usageIsSplitPerUser() {
		when(usageRepository.tokens(TENANT, NOV_1, DEC_1)).thenReturn(List.of(tokens(1L, "gpt-4.1", 600, 300),
				tokens(1L, "text-embedding-3-small", 50, 0), tokens(2L, "gpt-4.1", 10, 5), tokens(null, "gpt-4.1", 7, 7)));
		when(usageRepository.activityByUser(TENANT, NOV_1, DEC_1)).thenReturn(List.of(new UserActivity(3L, 2, 20, 4)));

		Map<Long, UserUsage> usage = service.currentMonthByUser(TENANT);

		assertThat(usage).containsOnlyKeys(1L, 2L, 3L);
		assertThat(usage.get(1L).llmInputTokens()).isEqualTo(650);
		assertThat(usage.get(1L).unpricedModels()).containsExactly("gpt-4.1", "text-embedding-3-small");
		assertThat(usage.get(2L).llmOutputTokens()).isEqualTo(5);
		assertThat(usage.get(3L).questions()).isEqualTo(20);
	}

	private static TokenUsageTotal tokens(Long userId, String model, long input, long output) {
		return new TokenUsageTotal(userId, model, input, output, BigDecimal.ZERO, input, output);
	}
}
