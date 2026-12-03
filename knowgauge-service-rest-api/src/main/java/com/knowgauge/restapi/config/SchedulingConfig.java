package com.knowgauge.restapi.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Turns on {@code @Scheduled} processing when a scheduled job is enabled: ingestion or recovery (ADR020).
 */
@Configuration
@EnableScheduling
@ConditionalOnExpression("${kg.ingestion.job.enabled:false} or ${kg.recovery.enabled:false}")
public class SchedulingConfig {
}
