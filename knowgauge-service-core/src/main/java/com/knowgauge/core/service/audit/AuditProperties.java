package com.knowgauge.core.service.audit;

import java.time.Period;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;

/** How long audit events are kept (ADR024). {@code cleanup-cron} is read by the job's {@code @Scheduled}. */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "kg.audit")
public class AuditProperties {

	/** Whether the cleanup job bean is created at all. */
	private boolean cleanupEnabled;

	/** A period such as {@code 12m} (months), {@code 1y} or {@code 90d}. */
	private Period retention = Period.ofMonths(12);

	@PostConstruct
	void validate() {
		if (retention == null || retention.isZero() || retention.isNegative()) {
			throw new IllegalStateException("kg.audit.retention (" + retention + ") must be longer than zero.");
		}
	}
}
