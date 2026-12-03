package com.knowgauge.core.service.recovery;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.OpenWork;

import lombok.extern.slf4j.Slf4j;

/**
 * Fails tests that stay CREATED and documents that stay INGESTING longer than {@code kg.recovery.stuck-after}: a restart
 * or crash interrupted them (ADR020). Runs at startup and every {@code kg.recovery.interval}, for all tenants, as the
 * system user. Safe with several app instances: each row is changed by a conditional update.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "kg.recovery.enabled", havingValue = "true")
public class StuckStateRecoveryJob {

	private final StuckStateRecoveryTransactionalServiceImpl recovery;
	private final ExecutionContext executionContext;
	private final RecoveryProperties properties;
	private final Clock clock;

	@Autowired
	public StuckStateRecoveryJob(StuckStateRecoveryTransactionalServiceImpl recovery,
			ExecutionContext executionContext, RecoveryProperties properties) {
		this(recovery, executionContext, properties, Clock.systemUTC());
	}

	StuckStateRecoveryJob(StuckStateRecoveryTransactionalServiceImpl recovery, ExecutionContext executionContext,
			RecoveryProperties properties, Clock clock) {
		this.recovery = recovery;
		this.executionContext = executionContext;
		this.properties = properties;
		this.clock = clock;
		log.info("Recovery of interrupted work enabled: stuck after {}, every {}", properties.getStuckAfter(),
				properties.getInterval());
	}

	@Scheduled(initialDelay = 0, fixedDelayString = "${kg.recovery.interval}")
	public void run() {
		Instant before = clock.instant().minus(properties.getStuckAfter());
		int tests = recover("Test", "testId", recovery.findStuckTests(before),
				work -> recovery.failTest(work, before));
		int documents = recover("Document", "documentId", recovery.findStuckDocuments(before),
				work -> recovery.failDocument(work, before));
		if (tests + documents > 0) {
			log.warn("Recovery: {} tests and {} documents marked FAILED after more than {}", tests, documents,
					properties.getStuckAfter());
		}
	}

	private interface Fail {
		boolean fail(OpenWork work);
	}

	private int recover(String kind, String mdcKey, List<OpenWork> found, Fail action) {
		int recovered = 0;
		for (OpenWork work : found) {
			try (MDC.MDCCloseable mdc = MDC.putCloseable(mdcKey, String.valueOf(work.id()))) {
				if (asSystem(work, () -> action.fail(work))) {
					recovered++;
					log.warn("Recovery: {} {} of tenant {} was interrupted, marked FAILED", kind, work.id(),
							work.tenantId());
				}
			} catch (RuntimeException e) {
				// The others still get their turn.
				log.error("Recovery: {} {} could not be marked FAILED", kind, work.id(), e);
			}
		}
		return recovered;
	}

	private boolean asSystem(OpenWork work, BooleanSupplier action) {
		boolean[] result = new boolean[1];
		executionContext.runAsSystem(work.tenantId(), () -> result[0] = action.getAsBoolean());
		return result[0];
	}
}
