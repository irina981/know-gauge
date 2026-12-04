package com.knowgauge.core.port.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.TenantSearch;
import com.knowgauge.core.model.TenantSummary;
import com.knowgauge.core.model.enums.TenantType;

public interface TenantRepository {
	Tenant save(Tenant tenant);

	Optional<Tenant> findById(Long id);

	/**
	 * Deletes the tenant with its users and every row of its content (topics, documents, chunks, tests with their
	 * questions, attempts and invitations, workspace invitations), its settings and its token usage (ADR021).
	 * Embeddings and stored files are not rows of this database: the caller removes them.
	 *
	 * @return whether the tenant existed
	 */
	boolean deleteWithUsersAndContent(Long tenantId);

	/** @return ids of the tenants of the given type, ascending */
	List<Long> findIdsByType(TenantType type);

	/**
	 * Tenants (user workspaces and libraries) with their owner, content counts and LLM tokens in the usage period,
	 * filtered and paged. Sort properties: {@code name}, {@code type}, {@code owner}, {@code topics},
	 * {@code documents}, {@code usage} (tokens), {@code createdAt}.
	 *
	 * @throws IllegalArgumentException for any other sort property
	 */
	Page<TenantSummary> findTenantSummaries(TenantSearch search, Pageable pageable, Instant usageFrom, Instant usageTo);

	/** One tenant with its owner, content counts and LLM tokens in the usage period. */
	Optional<TenantSummary> findTenantSummary(Long tenantId, Instant usageFrom, Instant usageTo);
}
