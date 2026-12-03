package com.knowgauge.core.service.recovery;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;

/** Recovery of interrupted work (ADR020). {@code interval} is also read by the job's {@code @Scheduled}. */
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "kg.recovery")
public class RecoveryProperties {

	static final Duration SHORTEST_STUCK_AFTER = Duration.ofMinutes(5);

	/** Whether the job bean is created at all. */
	private boolean enabled;

	/** How long a generation or ingestion may take; must be longer than the longest normal one. */
	private Duration stuckAfter = Duration.ofMinutes(30);

	/** Time between two runs. */
	private Duration interval = Duration.ofMinutes(10);

	@PostConstruct
	void validate() {
		if (stuckAfter == null || stuckAfter.compareTo(SHORTEST_STUCK_AFTER) < 0) {
			throw new IllegalStateException("kg.recovery.stuck-after (" + stuckAfter + ") must be at least "
					+ SHORTEST_STUCK_AFTER.toMinutes() + " minutes: shorter would fail work that is still running.");
		}
	}
}
