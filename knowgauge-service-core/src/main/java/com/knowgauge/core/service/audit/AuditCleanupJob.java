package com.knowgauge.core.service.audit;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.knowgauge.core.port.repository.AuditEventRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Deletes the audit events of all tenants older than {@code kg.audit.retention}, once a day (ADR024). With several app
 * instances each one runs it, which is harmless: it is a single delete, and the later ones find nothing left.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "kg.audit.cleanup-enabled", havingValue = "true")
public class AuditCleanupJob {

	private final AuditEventRepository repository;
	private final AuditProperties properties;
	private final Clock clock;

	@Autowired
	public AuditCleanupJob(AuditEventRepository repository, AuditProperties properties) {
		this(repository, properties, Clock.systemUTC());
	}

	AuditCleanupJob(AuditEventRepository repository, AuditProperties properties, Clock clock) {
		this.repository = repository;
		this.properties = properties;
		this.clock = clock;
	}

	@Scheduled(cron = "${kg.audit.cleanup-cron}", zone = "UTC")
	public void run() {
		Instant before = clock.instant().atZone(ZoneOffset.UTC).minus(properties.getRetention()).toInstant();
		int deleted = repository.deleteOccurredBefore(before);
		if (deleted > 0) {
			log.info("Audit: {} events from before {} deleted (kept for {})", deleted, before,
					properties.getRetention());
		}
	}
}
