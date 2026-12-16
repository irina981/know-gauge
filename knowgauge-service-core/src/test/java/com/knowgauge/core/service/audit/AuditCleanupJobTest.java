package com.knowgauge.core.service.audit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Clock;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import com.knowgauge.core.port.repository.AuditEventRepository;

class AuditCleanupJobTest {

	private final AuditEventRepository repository = mock(AuditEventRepository.class);
	private final AuditProperties properties = new AuditProperties();

	@Test
	void deletesEventsOlderThanTheRetention() {
		Clock clock = Clock.fixed(Instant.parse("2026-12-16T03:30:00Z"), ZoneOffset.UTC);

		new AuditCleanupJob(repository, properties, clock).run();

		verify(repository).deleteOccurredBefore(Instant.parse("2025-12-16T03:30:00Z"));
	}

	@Test
	void theRetentionMustBePositive() {
		properties.setRetention(Period.ZERO);

		assertThatThrownBy(properties::validate).isInstanceOf(IllegalStateException.class);
	}
}
