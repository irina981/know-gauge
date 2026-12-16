package com.knowgauge.restapi.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * As Spring Boot sets it up, but with an explicit order: the transaction begins before the audit aspect, which has the
 * lowest precedence, so audit events are written inside the transaction of the change (ADR024).
 */
@Configuration
@EnableTransactionManagement(proxyTargetClass = true, order = Ordered.LOWEST_PRECEDENCE - 1)
public class TransactionConfig {
}
