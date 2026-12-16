package com.knowgauge.core.port.repository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.knowgauge.core.model.AuditEvent;
import com.knowgauge.core.model.AuditEventSummary;
import com.knowgauge.core.model.AuditSearch;

/** Append-only store of audit events (ADR024). */
public interface AuditEventRepository {

	void appendAll(List<AuditEvent> events);

	/** @return the number of events deleted */
	int deleteOccurredBefore(Instant before);

	/** The events of every tenant, by time (newest first unless sorted ascending). */
	Page<AuditEventSummary> findAll(AuditSearch search, Pageable pageable);

	/**
	 * The events of one tenant as its own admins may see them. An event that changed none of the visible values is left
	 * out, and an actor from outside the tenant is hidden, also from the {@code actor} filter.
	 *
	 * @param visibleValues names of the values in {@code details} that may be shown; the caller removes the others
	 */
	Page<AuditEventSummary> findByTenantId(Long tenantId, Set<String> visibleValues, AuditSearch search,
			Pageable pageable);

	/** @return the names of the given tenants by id, also of deleted ones */
	Map<Long, String> findTenantNames(Set<Long> tenantIds);
}
