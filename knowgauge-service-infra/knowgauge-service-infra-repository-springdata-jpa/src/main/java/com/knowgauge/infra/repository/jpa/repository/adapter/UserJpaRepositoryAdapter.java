package com.knowgauge.infra.repository.jpa.repository.adapter;

import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import com.knowgauge.core.model.User;
import com.knowgauge.core.model.UserSearch;
import com.knowgauge.core.model.UserSummary;
import com.knowgauge.core.model.enums.Role;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.infra.repository.jpa.mapper.UserEntityMapper;
import com.knowgauge.infra.repository.jpa.repository.UserJpaRepository;

@Repository
public class UserJpaRepositoryAdapter implements UserRepository {

	/** The inner join leaves out the system user (no tenant); deleted users and tenants are left out by both entities. */
	private static final String FROM = " from UserEntity u join TenantEntity t on t.id = u.tenantId";
	/** Tests the user created in the usage period. */
	private static final String TESTS = "(select count(ts) from TestEntity ts where ts.createdBy = u.id"
			+ " and ts.createdAt >= :usageFrom and ts.createdAt < :usageTo)";
	/** AI tokens (input + output) of the user's calls in the usage period. */
	private static final String TOKENS = "(select coalesce(sum(tu.inputTokens + tu.outputTokens), 0L)"
			+ " from TokenUsageEntity tu where tu.userId = u.id and tu.occurredAt >= :usageFrom and tu.occurredAt < :usageTo)";
	/** The name of whoever deactivated the user (KG-73); {@code null} if active or that user was deleted. */
	private static final String DEACTIVATED_BY = "(select coalesce(d.displayName, d.email) from UserEntity d"
			+ " where d.id = u.deactivatedBy)";
	private static final String SELECT = "select new com.knowgauge.core.model.UserSummary(u.id, u.email, u.displayName,"
			+ " t.id, t.name, t.type, u.createdAt, u.lastSeenAt, " + TESTS + ", " + TOKENS + ", u.deactivatedAt, "
			+ DEACTIVATED_BY + ")";

	/** Sortable columns of the admin list and their JPQL expressions. */
	private static final Map<String, String> SORT_EXPRESSIONS = Map.of(
			"name", "lower(coalesce(u.displayName, u.email))",
			"email", "lower(u.email)",
			"tenant", "lower(t.name)",
			"createdAt", "u.createdAt",
			"lastSeenAt", "u.lastSeenAt",
			"tests", TESTS,
			"usage", TOKENS);

	@PersistenceContext
	private EntityManager em;

	private final UserJpaRepository jpaRepository;
	private final UserEntityMapper mapper;

	public UserJpaRepositoryAdapter(UserJpaRepository jpaRepository, UserEntityMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	/**
	 * Saving never changes whether the user is deactivated (KG-73): the merged entity would come back with the
	 * read-only columns empty, so the saved user keeps the values it was given.
	 */
	@Override
	public User save(User user) {
		User saved = mapper.toDomain(jpaRepository.save(mapper.toEntity(user)));
		saved.setDeactivatedAt(user.getDeactivatedAt());
		saved.setDeactivatedBy(user.getDeactivatedBy());
		return saved;
	}

	@Override
	public Optional<User> findById(Long id) {
		return jpaRepository.findById(id).map(mapper::toDomain);
	}

	@Override
	public Optional<User> findByExternalId(String externalId) {
		return jpaRepository.findByExternalId(externalId).map(mapper::toDomain);
	}

	@Override
	public List<User> findByTenantId(Long tenantId) {
		return jpaRepository.findByTenantId(tenantId).stream().map(mapper::toDomain).toList();
	}

	@Override
	public boolean isDeleted(String externalId) {
		return jpaRepository.existsDeletedByExternalId(externalId);
	}

	@Override
	public Optional<String> findDeletedUserName(Long id) {
		return jpaRepository.findDeletedUserName(id);
	}

	@Override
	public boolean softDelete(Long id, Long deletedBy) {
		em.flush();
		int users = em.createNativeQuery("UPDATE users SET deleted = TRUE, updated_at = CURRENT_TIMESTAMP,"
				+ " updated_by = :deletedBy"
				+ " WHERE id = :id AND deleted = FALSE").setParameter("id", id).setParameter("deletedBy", deletedBy)
				.executeUpdate();
		em.clear();
		return users > 0;
	}

	@Override
	public boolean setDeactivated(Long id, Long deactivatedBy) {
		em.flush();
		String sql = deactivatedBy != null
				? "UPDATE users SET deactivated_at = CURRENT_TIMESTAMP, deactivated_by = :by"
						+ " WHERE id = :id AND deleted = FALSE AND deactivated_at IS NULL"
				: "UPDATE users SET deactivated_at = NULL, deactivated_by = NULL"
						+ " WHERE id = :id AND deleted = FALSE AND deactivated_at IS NOT NULL";
		Query update = em.createNativeQuery(sql).setParameter("id", id);
		if (deactivatedBy != null) {
			update.setParameter("by", deactivatedBy);
		}
		int users = update.executeUpdate();
		em.clear();
		return users > 0;
	}

	@Override
	public Page<UserSummary> findUserSummaries(UserSearch search, Pageable pageable, Instant usageFrom,
			Instant usageTo) {
		StringBuilder where = new StringBuilder(" where 1 = 1");
		Map<String, Object> params = new HashMap<>();
		if (search != null && search.text() != null && !search.text().isBlank()) {
			where.append(" and (lower(u.displayName) like :text or lower(u.email) like :text)");
			params.put("text", "%" + search.text().trim().toLowerCase(Locale.ROOT) + "%");
		}
		if (search != null && search.tenantId() != null) {
			where.append(" and t.id = :tenantId");
			params.put("tenantId", search.tenantId());
		}
		if (search != null && search.role() != null) {
			where.append(" and :role member of u.roles");
			params.put("role", search.role());
		}
		if (search != null && search.active() != null) {
			where.append(search.active() ? " and u.deactivatedAt is null" : " and u.deactivatedAt is not null");
		}
		if (search != null && search.admin() != null) {
			where.append(search.admin() ? " and " : " and not ").append(":adminRole member of u.roles");
			params.put("adminRole", Role.ADMIN);
		}

		StringBuilder order = new StringBuilder();
		for (Sort.Order o : pageable.getSort()) {
			String expression = SORT_EXPRESSIONS.get(o.getProperty());
			if (expression == null) {
				// UserAdminServiceImpl checks the property first (UserSearch.SORTABLE).
				throw new IllegalArgumentException("Cannot sort users by '" + o.getProperty() + "'");
			}
			order.append(order.isEmpty() ? " order by " : ", ").append(expression).append(o.isAscending() ? " asc" : " desc");
		}
		// A stable order, so pages never repeat or skip a user.
		order.append(order.isEmpty() ? " order by " : ", ").append("u.id asc");

		TypedQuery<UserSummary> query = em.createQuery(SELECT + FROM + where + order, UserSummary.class);
		TypedQuery<Long> count = em.createQuery("select count(u)" + FROM + where, Long.class);
		params.forEach((name, value) -> {
			query.setParameter(name, value);
			count.setParameter(name, value);
		});
		// Only the list selects (and may sort by) the tests and tokens; the count does not.
		query.setParameter("usageFrom", usageFrom).setParameter("usageTo", usageTo);
		if (pageable.isPaged()) {
			query.setFirstResult((int) pageable.getOffset()).setMaxResults(pageable.getPageSize());
		}
		List<UserSummary> rows = query.getResultList();
		Map<Long, Set<Role>> roles = rolesOf(rows.stream().map(UserSummary::userId).toList());
		return new PageImpl<>(rows.stream().map(row -> row.withRoles(roles.getOrDefault(row.userId(), Set.of()))).toList(),
				pageable, count.getSingleResult());
	}

	/** The roles of the given users, in one query rather than one per user. */
	private Map<Long, Set<Role>> rolesOf(List<Long> userIds) {
		Map<Long, Set<Role>> roles = new HashMap<>();
		if (userIds.isEmpty()) {
			return roles;
		}
		em.createQuery("select u.id, r from UserEntity u join u.roles r where u.id in :ids", Object[].class)
				.setParameter("ids", userIds).getResultList()
				.forEach(row -> roles.computeIfAbsent((Long) row[0], id -> EnumSet.noneOf(Role.class)).add((Role) row[1]));
		return roles;
	}
}
