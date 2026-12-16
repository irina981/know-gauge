package com.knowgauge.infra.repository.jpa.repository.adapter;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.AuditEvent;
import com.knowgauge.core.model.AuditEventSummary;
import com.knowgauge.core.model.AuditSearch;
import com.knowgauge.core.port.repository.AuditEventRepository;
import com.knowgauge.infra.repository.jpa.mapper.AuditEventEntityMapper;
import com.knowgauge.infra.repository.jpa.repository.AuditEventJpaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;

@Repository
public class AuditEventJpaRepositoryAdapter implements AuditEventRepository {

	/** Native, so deleted users and tenants keep their names: the entities' restriction hides them from JPQL (KG-80). */
	private static final String FROM = " FROM audit_events e LEFT JOIN users a ON a.id = e.actor_user_id"
			+ " LEFT JOIN users ou ON e.object_type = 'USER' AND ou.id = e.object_id"
			+ " LEFT JOIN tenants ot ON e.object_type = 'TENANT' AND ot.id = e.object_id"
			+ " LEFT JOIN tenants t ON t.id = e.tenant_id";

	/**
	 * Whether the actor is not from the tenant: an application admin, or someone who neither belongs to it nor has an
	 * event in it (everyone who left it for another tenant has one).
	 */
	private static final String OUTSIDER = "(e.actor_user_id <> 0 AND (EXISTS (SELECT 1 FROM user_roles ar"
			+ " WHERE ar.user_id = e.actor_user_id AND ar.role_code = 'ADMIN')"
			+ " OR (a.tenant_id IS DISTINCT FROM :tenantId AND NOT EXISTS (SELECT 1 FROM audit_events m"
			+ " WHERE m.object_type = 'USER' AND m.object_id = e.actor_user_id AND m.tenant_id = :tenantId))))";

	@PersistenceContext
	private EntityManager em;

	private final AuditEventJpaRepository jpaRepository;
	private final AuditEventEntityMapper mapper;

	public AuditEventJpaRepositoryAdapter(AuditEventJpaRepository jpaRepository, AuditEventEntityMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	@Override
	@Transactional
	public void appendAll(List<AuditEvent> events) {
		if (events.stream().anyMatch(event -> event.getId() != null)) {
			throw new IllegalArgumentException("Audit events are append-only");
		}
		jpaRepository.saveAll(events.stream().map(mapper::toEntity).toList());
	}

	@Override
	@Transactional
	public int deleteOccurredBefore(Instant before) {
		return jpaRepository.deleteOccurredBefore(before);
	}

	@Override
	public Page<AuditEventSummary> findAll(AuditSearch search, Pageable pageable) {
		StringBuilder where = new StringBuilder(" WHERE 1 = 1");
		Map<String, Object> params = new HashMap<>();
		if (search.tenantId() != null) {
			where.append(" AND e.tenant_id = :tenantId");
			params.put("tenantId", search.tenantId());
		}
		return find("FALSE", where, params, search, pageable);
	}

	@Override
	public Page<AuditEventSummary> findByTenantId(Long tenantId, Set<String> visibleValues, AuditSearch search,
			Pageable pageable) {
		StringBuilder where = new StringBuilder(" WHERE e.tenant_id = :tenantId AND (e.details IS NULL"
				+ " OR EXISTS (SELECT 1 FROM jsonb_object_keys(e.details) AS k(name) WHERE k.name IN (:visibleValues)))");
		Map<String, Object> params = new HashMap<>();
		params.put("tenantId", tenantId);
		params.put("visibleValues", visibleValues);
		return find(OUTSIDER, where, params, search, pageable);
	}

	/** @param hidden SQL condition for the events whose actor may not be named; such a name stays in the database */
	private Page<AuditEventSummary> find(String hidden, StringBuilder where, Map<String, Object> params,
			AuditSearch search, Pageable pageable) {
		if (search.from() != null) {
			where.append(" AND e.occurred_at >= :from");
			params.put("from", search.from());
		}
		if (search.to() != null) {
			where.append(" AND e.occurred_at < :to");
			params.put("to", search.to());
		}
		if (search.action() != null) {
			where.append(" AND e.action = :action");
			params.put("action", search.action().name());
		}
		if (search.objectType() != null) {
			where.append(" AND e.object_type = :objectType");
			params.put("objectType", search.objectType().name());
		}
		if (hasText(search.actor())) {
			where.append(" AND NOT ").append(hidden)
					.append(" AND (lower(a.display_name) LIKE :actor OR lower(a.email) LIKE :actor)");
			params.put("actor", like(search.actor()));
		}
		if (hasText(search.object())) {
			where.append(" AND (lower(ou.display_name) LIKE :object OR lower(ou.email) LIKE :object"
					+ " OR lower(ot.name) LIKE :object)");
			params.put("object", like(search.object()));
		}

		String direction = pageable.getSort().stream().anyMatch(Sort.Order::isAscending) ? " ASC" : " DESC";
		Query query = em.createNativeQuery("SELECT e.id, CASE WHEN " + hidden
				+ " THEN NULL ELSE COALESCE(a.display_name, a.email) END, COALESCE(a.deleted, FALSE), " + hidden
				+ ", COALESCE(ou.display_name, ou.email, ot.name), COALESCE(ou.deleted, ot.deleted, FALSE), t.name,"
				+ " COALESCE(t.deleted, FALSE)" + FROM + where + " ORDER BY e.occurred_at" + direction + ", e.id"
				+ direction);
		Query count = em.createNativeQuery("SELECT count(*)" + FROM + where);
		params.forEach((name, value) -> {
			query.setParameter(name, value);
			count.setParameter(name, value);
		});
		if (pageable.isPaged()) {
			query.setFirstResult((int) pageable.getOffset()).setMaxResults(pageable.getPageSize());
		}
		@SuppressWarnings("unchecked")
		List<Object[]> rows = query.getResultList();
		Map<Long, AuditEvent> events = jpaRepository.findAllById(rows.stream().map(row -> id(row[0])).toList())
				.stream().map(mapper::toDomain).collect(Collectors.toMap(AuditEvent::getId, Function.identity()));
		return new PageImpl<>(rows.stream()
				.map(row -> new AuditEventSummary(events.get(id(row[0])), (String) row[1], (Boolean) row[2],
						(Boolean) row[3], (String) row[4], (Boolean) row[5], (String) row[6], (Boolean) row[7]))
				.toList(), pageable, ((Number) count.getSingleResult()).longValue());
	}

	@Override
	public Map<Long, String> findTenantNames(Set<Long> tenantIds) {
		Map<Long, String> names = new HashMap<>();
		if (!tenantIds.isEmpty()) {
			@SuppressWarnings("unchecked")
			List<Object[]> rows = em.createNativeQuery("SELECT id, name FROM tenants WHERE id IN (:ids)")
					.setParameter("ids", tenantIds).getResultList();
			rows.forEach(row -> names.put(id(row[0]), (String) row[1]));
		}
		return names;
	}

	private static Long id(Object value) {
		return ((Number) value).longValue();
	}

	private static boolean hasText(String text) {
		return text != null && !text.isBlank();
	}

	private static String like(String text) {
		return "%" + text.trim().toLowerCase(Locale.ROOT) + "%";
	}
}
