package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.knowgauge.infra.repository.jpa.repository.AttemptAnswerJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.AttemptJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.AuditEventJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.DocumentChunkJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.DocumentJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.DocumentSectionJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.GenerationRunJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.TenantInvitationJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.TestEventJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.TestInvitationJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.TestJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.TestQuestionJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.TestQuestionVersionJpaRepository;
import com.knowgauge.infra.repository.jpa.repository.TopicJpaRepository;
import com.knowgauge.infra.vectorstore.pgvector.jpa.repository.ChunkEmbeddingJpaRepository;

/**
 * Every query of a repository with tenants' data filters by tenant, so a new query without it fails here. A method
 * inherited from JpaRepository (findById) is not covered: use a {@code findByTenantIdAndId} instead.
 */
class TenantFilterTest {

	private static final List<Class<?>> REPOSITORIES = List.of(AttemptAnswerJpaRepository.class,
			AttemptJpaRepository.class, AuditEventJpaRepository.class, DocumentChunkJpaRepository.class, DocumentJpaRepository.class,
			DocumentSectionJpaRepository.class, GenerationRunJpaRepository.class, TenantInvitationJpaRepository.class,
			TestEventJpaRepository.class, TestInvitationJpaRepository.class, TestJpaRepository.class,
			TestQuestionJpaRepository.class, TestQuestionVersionJpaRepository.class, TopicJpaRepository.class,
			ChunkEmbeddingJpaRepository.class);

	private static final Set<String> ACROSS_TENANTS = Set.of(
			// the random token names the row, and with it the tenant
			"findByPublicToken",
			// at sign-in, by the user's own verified email
			"findFirstByEmailAndAcceptedAtIsNullOrderByCreatedAtAscIdAsc",
			// jobs: they return tenant ids, and the work then runs in each tenant
			"findTenantIdsByStatus", "findIngestingSinceBefore", "findCreatedSinceBefore",
			// the daily cleanup; the log itself is read by AuditEventJpaRepositoryAdapter (TenantIsolationIT)
			"deleteOccurredBefore");

	@Test
	void everyQueryFiltersByTenant() {
		List<String> unfiltered = REPOSITORIES.stream().flatMap(r -> Stream.of(r.getDeclaredMethods()))
				.filter(m -> !m.isSynthetic() && !ACROSS_TENANTS.contains(m.getName()))
				.filter(m -> !filtersByTenant(m)).map(m -> m.getDeclaringClass().getSimpleName() + "." + m.getName())
				.toList();

		assertThat(unfiltered).isEmpty();
	}

	private static boolean filtersByTenant(Method method) {
		Query query = method.getAnnotation(Query.class);
		if (query == null) {
			return method.getName().contains("ByTenantId");
		}
		return query.value().contains(":tenantId") && Arrays.stream(method.getParameters())
				.map(TenantFilterTest::name).anyMatch(name -> name.startsWith("tenantId"));
	}

	private static String name(Parameter parameter) {
		Param param = parameter.getAnnotation(Param.class);
		return param == null ? parameter.getName() : param.value();
	}
}
