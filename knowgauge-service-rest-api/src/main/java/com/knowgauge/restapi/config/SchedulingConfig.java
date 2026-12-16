package com.knowgauge.restapi.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on {@code @Scheduled} processing when a scheduled job is enabled: ingestion, recovery (ADR020) or the
 * audit cleanup (ADR024).
 */
@Configuration
@EnableScheduling
@ConditionalOnExpression("${kg.ingestion.job.enabled:false} or ${kg.recovery.enabled:false}"
		+ " or ${kg.audit.cleanup-enabled:false}")
public class SchedulingConfig {
}
