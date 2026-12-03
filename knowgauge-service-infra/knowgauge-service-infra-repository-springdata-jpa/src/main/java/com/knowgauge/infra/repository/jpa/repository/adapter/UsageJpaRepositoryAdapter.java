package com.knowgauge.infra.repository.jpa.repository.adapter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Repository;

import com.knowgauge.core.model.TokenUsageTotal;
import com.knowgauge.core.model.UsageSummary;
import com.knowgauge.core.model.UserActivity;
import com.knowgauge.core.port.repository.UsageRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/** Aggregates over the main database; every query filters by tenant. */
@Repository
public class UsageJpaRepositoryAdapter implements UsageRepository {

	@PersistenceContext
	private EntityManager em;

	@Override
	public UsageSummary summarize(Long tenantId, Instant from, Instant to) {
		Object[] content = (Object[]) em.createQuery("""
				SELECT COUNT(d), COALESCE(SUM(CASE WHEN d.status = com.knowgauge.core.model.enums.DocumentStatus.INGESTED
				THEN 1 ELSE 0 END), 0), COALESCE(SUM(d.fileSizeBytes), 0)
				FROM DocumentEntity d WHERE d.tenantId = :tenantId""").setParameter("tenantId", tenantId)
				.getSingleResult();
		long topics = count("SELECT COUNT(t) FROM TopicEntity t WHERE t.tenantId = :tenantId", tenantId, null, null);
		long tests = count("SELECT COUNT(t) FROM TestEntity t WHERE t.tenantId = :tenantId"
				+ " AND t.createdAt >= :from AND t.createdAt < :to", tenantId, from, to);
		// LLM-written versions: version 1 of every generated question and every regeneration.
		long questions = count("SELECT COUNT(v) FROM TestQuestionVersionEntity v WHERE v.tenantId = :tenantId"
				+ " AND v.origin IN (com.knowgauge.core.model.enums.VersionOrigin.GENERATED,"
				+ " com.knowgauge.core.model.enums.VersionOrigin.REGENERATED)"
				+ " AND v.createdAt >= :from AND v.createdAt < :to", tenantId, from, to);
		long attempts = count("SELECT COUNT(a) FROM AttemptEntity a WHERE a.tenantId = :tenantId"
				+ " AND a.submittedAt >= :from AND a.submittedAt < :to", tenantId, from, to);
		Object[] tokens = (Object[]) em.createQuery("""
				SELECT COALESCE(SUM(u.inputTokens), 0), COALESCE(SUM(u.outputTokens), 0)
				FROM TokenUsageEntity u
				WHERE u.tenantId = :tenantId AND u.occurredAt >= :from AND u.occurredAt < :to""")
				.setParameter("tenantId", tenantId).setParameter("from", from).setParameter("to", to)
				.getSingleResult();
		return UsageSummary.builder().periodStart(from).periodEnd(to).topics(topics)
				.documents(toLong(content[0])).ingestedDocuments(toLong(content[1])).storageBytes(toLong(content[2]))
				.tests(tests).questions(questions).submittedAttempts(attempts).llmInputTokens(toLong(tokens[0]))
				.llmOutputTokens(toLong(tokens[1])).build();
	}

	@Override
	public List<TokenUsageTotal> tokens(Long tenantId, Instant from, Instant to) {
		List<Object[]> rows = em.createQuery("""
				SELECT u.userId, u.model, SUM(u.inputTokens), SUM(u.outputTokens), SUM(u.costUsd),
				SUM(CASE WHEN u.costUsd IS NULL THEN u.inputTokens ELSE 0L END),
				SUM(CASE WHEN u.costUsd IS NULL THEN u.outputTokens ELSE 0L END)
				FROM TokenUsageEntity u
				WHERE u.tenantId = :tenantId AND u.occurredAt >= :from AND u.occurredAt < :to
				GROUP BY u.userId, u.model""", Object[].class).setParameter("tenantId", tenantId)
				.setParameter("from", from).setParameter("to", to).getResultList();
		return rows.stream()
				.map(row -> new TokenUsageTotal((Long) row[0], (String) row[1], toLong(row[2]), toLong(row[3]),
						row[4] == null ? BigDecimal.ZERO : (BigDecimal) row[4], toLong(row[5]), toLong(row[6])))
				.toList();
	}

	@Override
	public List<UserActivity> activityByUser(Long tenantId, Instant from, Instant to) {
		Map<Long, Long> tests = countByUser("SELECT t.createdBy, COUNT(t) FROM TestEntity t"
				+ " WHERE t.tenantId = :tenantId AND t.createdAt >= :from AND t.createdAt < :to"
				+ " GROUP BY t.createdBy", tenantId, from, to);
		Map<Long, Long> questions = countByUser("SELECT t.createdBy, COUNT(v)"
				+ " FROM TestQuestionVersionEntity v JOIN TestQuestionEntity q ON q.id = v.questionId"
				+ " JOIN TestEntity t ON t.id = q.testId WHERE v.tenantId = :tenantId"
				+ " AND v.origin IN (com.knowgauge.core.model.enums.VersionOrigin.GENERATED,"
				+ " com.knowgauge.core.model.enums.VersionOrigin.REGENERATED)"
				+ " AND v.createdAt >= :from AND v.createdAt < :to GROUP BY t.createdBy", tenantId, from, to);
		Map<Long, Long> attempts = countByUser("SELECT t.createdBy, COUNT(a)"
				+ " FROM AttemptEntity a JOIN TestEntity t ON t.id = a.testId WHERE a.tenantId = :tenantId"
				+ " AND a.submittedAt >= :from AND a.submittedAt < :to GROUP BY t.createdBy", tenantId, from, to);
		Set<Long> users = new HashSet<>(tests.keySet());
		users.addAll(questions.keySet());
		users.addAll(attempts.keySet());
		return users.stream().map(id -> new UserActivity(id, tests.getOrDefault(id, 0L),
				questions.getOrDefault(id, 0L), attempts.getOrDefault(id, 0L))).toList();
	}

	private Map<Long, Long> countByUser(String jpql, Long tenantId, Instant from, Instant to) {
		Map<Long, Long> counts = new HashMap<>();
		em.createQuery(jpql, Object[].class).setParameter("tenantId", tenantId).setParameter("from", from)
				.setParameter("to", to).getResultList().forEach(row -> counts.put((Long) row[0], toLong(row[1])));
		return counts;
	}

	@Override
	public List<String> findUsedModels() {
		return em.createQuery("SELECT DISTINCT u.model FROM TokenUsageEntity u WHERE u.model IS NOT NULL ORDER BY u.model",
				String.class).getResultList();
	}

	private long count(String jpql, Long tenantId, Instant from, Instant to) {
		var query = em.createQuery(jpql, Long.class).setParameter("tenantId", tenantId);
		if (from != null) {
			query.setParameter("from", from).setParameter("to", to);
		}
		return query.getSingleResult();
	}

	private static long toLong(Object value) {
		return value == null ? 0 : ((Number) value).longValue();
	}
}
