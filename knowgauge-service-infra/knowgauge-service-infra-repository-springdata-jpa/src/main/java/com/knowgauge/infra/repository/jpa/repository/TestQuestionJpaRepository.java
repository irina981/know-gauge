package com.knowgauge.infra.repository.jpa.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.knowgauge.core.model.enums.QuestionStatus;
import com.knowgauge.infra.repository.jpa.entity.TestQuestionEntity;

@Repository
public interface TestQuestionJpaRepository extends JpaRepository<TestQuestionEntity, Long> {

	Optional<TestQuestionEntity> findByTenantIdAndId(Long tenantId, Long id);

	List<TestQuestionEntity> findByTenantIdAndTestIdOrderByQuestionIndexAsc(Long tenantId, Long testId);

	/**
	 * Optimistic switch: only succeeds while the slot still points at the
	 * expected version.
	 */
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update TestQuestionEntity q
			   set q.currentVersionId = :newVersionId,
			       q.status = :status,
			       q.updatedAt = :now,
			       q.updatedBy = :actor
			 where q.tenantId = :tenantId
			   and q.id = :questionId
			   and q.currentVersionId = :expectedVersionId
			""")
	int switchCurrentVersion(@Param("tenantId") Long tenantId, @Param("questionId") Long questionId,
			@Param("expectedVersionId") Long expectedVersionId, @Param("newVersionId") Long newVersionId,
			@Param("status") QuestionStatus status, @Param("actor") Long actor, @Param("now") Instant now);

	/**
	 * Rows of (chunk id, question id, question text): the chunks of the given documents with the same text (checksum) as
	 * a chunk a question was written from.
	 */
	@Query(value = """
			select distinct c.id, q.id as question_id, v.question_text
			  from tests t
			  join test_questions q on q.test_id = t.id
			  join test_question_versions v on v.id = q.current_version_id
			 cross join lateral jsonb_array_elements_text(v.source_chunk_ids_json) as source(chunk_id)
			  join document_chunks used on used.id = cast(source.chunk_id as bigint)
			  join document_chunks c on c.checksum = used.checksum
			 where t.tenant_id = :tenantId
			   and t.status not in ('CREATED', 'FAILED')
			   and c.document_id in (:documentIds)
			 order by question_id
			""", nativeQuery = true)
	List<Object[]> findUsedChunks(@Param("tenantId") Long tenantId, @Param("documentIds") Collection<Long> documentIds);
}
