package com.knowgauge.core.service.recovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.OpenWork;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.port.repository.DocumentRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.service.history.TestHistoryRecorder;

/** Interrupted generations and ingestions become FAILED (ADR020). */
class StuckStateRecoveryJobTest {

	private static final Instant NOW = Instant.parse("2026-12-03T12:00:00Z");
	private static final Instant BEFORE = Instant.parse("2026-12-03T11:30:00Z");
	private static final long TENANT = 7L;
	private static final OpenWork WORK = new OpenWork(TENANT, 42L);

	private final TestRepository tests = mock(TestRepository.class);
	private final DocumentRepository documents = mock(DocumentRepository.class);
	private final TestHistoryRecorder history = mock(TestHistoryRecorder.class);
	private final ExecutionContext context = mock(ExecutionContext.class);
	private StuckStateRecoveryJob job;

	@BeforeEach
	void setUp() {
		doAnswer(inv -> {
			inv.getArgument(1, Runnable.class).run();
			return null;
		}).when(context).runAsSystem(anyLong(), any());
		when(tests.findCreatedSinceBefore(BEFORE)).thenReturn(List.of());
		when(documents.findIngestingSinceBefore(BEFORE)).thenReturn(List.of());
		when(tests.markFailed(anyLong(), anyLong(), anyString(), any())).thenReturn(1);
		job = new StuckStateRecoveryJob(new StuckStateRecoveryTransactionalServiceImpl(tests, documents, history),
				context, new RecoveryProperties(), Clock.fixed(NOW, ZoneOffset.UTC));
	}

	private void givenTest(TestStatus status, Instant startedAt) {
		when(tests.findCreatedSinceBefore(BEFORE)).thenReturn(List.of(WORK));
		when(tests.findByTenantIdAndIdForUpdate(TENANT, 42L)).thenReturn(Optional.of(com.knowgauge.core.model.Test
				.builder().id(42L).tenantId(TENANT).status(status).generationStartedAt(startedAt).build()));
	}

	private void verifyTestNotFailed() {
		verify(tests, never()).markFailed(anyLong(), anyLong(), anyString(), any());
		verify(history, never()).statusChanged(anyLong(), anyLong(), any(), any(), any());
	}

	@Test
	void aTestCreatedTooLongAgoFailsAndItsHistorySaysSo() {
		givenTest(TestStatus.CREATED, BEFORE.minusSeconds(1));

		job.run();

		verify(tests).markFailed(eq(TENANT), eq(42L), eq(StuckStateRecoveryTransactionalServiceImpl.TEST_MESSAGE), any());
		verify(history).statusChanged(eq(TENANT), eq(42L), eq(TestStatus.FAILED), any(), any());
		verify(context).runAsSystem(eq(TENANT), any());
	}

	@Test
	void aTestWithoutAStartTimeFails() {
		givenTest(TestStatus.CREATED, null);

		job.run();

		verify(tests).markFailed(anyLong(), anyLong(), anyString(), any());
	}

	@Test
	void aTestThatFinishedMeanwhileIsLeftAlone() {
		givenTest(TestStatus.GENERATED, BEFORE.minusSeconds(1));

		job.run();

		verifyTestNotFailed();
	}

	@Test
	void aYoungTestIsLeftAlone() {
		givenTest(TestStatus.CREATED, BEFORE);

		job.run();

		verifyTestNotFailed();
	}

	@Test
	void aDocumentIngestingTooLongFails() {
		when(documents.findIngestingSinceBefore(BEFORE)).thenReturn(List.of(WORK));

		job.run();

		verify(documents).markFailedIfStartedBefore(TENANT, 42L, BEFORE,
				StuckStateRecoveryTransactionalServiceImpl.DOCUMENT_MESSAGE);
	}

	@Test
	void oneFailureDoesNotStopTheOthers() {
		when(documents.findIngestingSinceBefore(BEFORE)).thenReturn(List.of(WORK, new OpenWork(8L, 43L)));
		when(documents.markFailedIfStartedBefore(eq(TENANT), anyLong(), any(), anyString()))
				.thenThrow(new IllegalStateException("database gone"));

		assertThatCode(job::run).doesNotThrowAnyException();

		verify(documents).markFailedIfStartedBefore(eq(8L), eq(43L), any(), anyString());
	}

	@Test
	void aStuckAfterShorterThanFiveMinutesIsRefused() {
		RecoveryProperties properties = new RecoveryProperties();
		assertThatCode(properties::validate).doesNotThrowAnyException();
		assertThat(properties.getStuckAfter()).isEqualTo(Duration.ofMinutes(30));

		properties.setStuckAfter(Duration.ofMinutes(4));

		assertThatThrownBy(properties::validate).isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("kg.recovery.stuck-after");
	}
}
