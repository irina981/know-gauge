package com.knowgauge.core.service.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.knowgauge.core.model.AuditSearch;

/** Reads the audit log (ADR024). The callers check who may read which tenant's. */
public interface AuditLogService {

	/**
	 * Every tenant's events, for an {@code ADMIN}; newest first unless sorted ascending.
	 *
	 * @throws IllegalArgumentException for a sort property other than {@link AuditSearch#SORTABLE}
	 */
	Page<AuditEntry> all(AuditSearch search, Pageable pageable);

	/**
	 * One tenant's events as its own admins see them: without its limits, without naming an application admin or
	 * another tenant. {@code search.tenantId()} is ignored.
	 *
	 * @throws IllegalArgumentException as {@link #all}
	 */
	Page<AuditEntry> ofTenant(long tenantId, AuditSearch search, Pageable pageable);
}
