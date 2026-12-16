package com.knowgauge.core.port.repository;

import java.time.Instant;
import java.util.List;

import com.knowgauge.core.model.AuditEvent;

/** Append-only store of audit events (ADR024). */
public interface AuditEventRepository {

	void appendAll(List<AuditEvent> events);

	/** @return the number of events deleted */
	int deleteOccurredBefore(Instant before);
}
