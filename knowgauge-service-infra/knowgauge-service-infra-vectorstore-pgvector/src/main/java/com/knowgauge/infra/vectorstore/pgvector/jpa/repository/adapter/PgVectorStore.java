package com.knowgauge.infra.vectorstore.pgvector.jpa.repository.adapter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.hibernate.query.NativeQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.DocChunkCount;
import com.knowgauge.core.model.EmbeddingModelCount;
import com.knowgauge.core.port.vectorstore.VectorStore;
import com.knowgauge.infra.vectorstore.pgvector.jpa.entity.ChunkEmbeddingEntity;
import com.knowgauge.infra.vectorstore.pgvector.jpa.mapper.ChunkEmbeddingEntityMapper;
import com.knowgauge.infra.vectorstore.pgvector.jpa.repository.ChunkEmbeddingJpaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * PgVector-backed VectorStore adapter that retrieves chunk embeddings from the
 * pgvector database.
 *
 * This adapter currently supports "balanced random selection" strategies: -
 * BALANCED_PER_DOCS: diversify across documents (each document contributes ~
 * equally) - BALANCED_PER_DOC_CHUNKS: proportional to document chunk volume
 * (size-aware balancing)
 *
 * FOCUSED mode is a similarity search instead ({@link #findNearest}): ORDER BY
 * cosine distance to the embedded focus text.
 *
 * Selection approach overview (BALANCED modes): 1) Compute corpus shape (how
 * many chunks exist per document in the scope). 2) Compute per-document quotas
 * (budgets) based on selected coverage mode. 3) Over-fetch candidates: up to
 * maxQuota rows per document using window function row_number(). 4) Shuffle
 * candidates to mix documents. 5) Apply budgets + checksum dedupe in-memory
 * until we reach the requested limit.
 *
 * This keeps DB load bounded even for very large documents while still
 * returning a diverse set.
 */
@Repository
public class PgVectorStore implements VectorStore {

	@PersistenceContext(unitName = "pgvector")
	private EntityManager em;

	private final ChunkEmbeddingJpaRepository jpaRepository;
	private final ChunkEmbeddingEntityMapper mapper;

	public PgVectorStore(ChunkEmbeddingJpaRepository jpaRepository, ChunkEmbeddingEntityMapper mapper) {
		this.jpaRepository = jpaRepository;
		this.mapper = mapper;
	}

	@Override
	public ChunkEmbedding save(ChunkEmbedding domain) {
		return mapper.toDomain(jpaRepository.save(mapper.toEntity(domain)));
	}

	@Override
	public Optional<ChunkEmbedding> findByTenantIdAndChunkIdAndEmbeddingModel(Long tenantId, Long chunkId,
			String embeddingModel) {
		return jpaRepository.findByTenantIdAndChunkIdAndEmbeddingModel(tenantId, chunkId, embeddingModel)
				.map(mapper::toDomain);
	}

	@Override
	public List<ChunkEmbedding> findByTenantIdAndChunkIdInAndEmbeddingModel(Long tenantId, Collection<Long> chunkIds,
			String embeddingModel) {
		return jpaRepository.findByTenantIdAndChunkIdInAndEmbeddingModel(tenantId, chunkIds, embeddingModel).stream()
				.map(mapper::toDomain).toList();
	}

	@Override
	public long deleteByTenantIdAndDocumentIdAndDocumentVersionAndEmbeddingModel(Long tenantId, Long documentId,
			Integer documentVersion, String embeddingModel) {
		return jpaRepository.deleteByTenantIdAndDocumentIdAndDocumentVersionAndEmbeddingModel(tenantId, documentId,
				documentVersion, embeddingModel);
	}

	@Override
	public long deleteByTenantIdAndChunkId(Long tenantId, Long chunkId) {
		return jpaRepository.deleteByTenantIdAndChunkId(tenantId, chunkId);
	}

	@Override
	public long deleteByTenantId(Long tenantId) {
		return jpaRepository.deleteByTenantId(tenantId);
	}

	@Override
	public List<ChunkEmbedding> saveAll(List<ChunkEmbedding> embeddings) {
		return jpaRepository.saveAll(embeddings.stream().map(mapper::toEntity).toList()).stream().map(mapper::toDomain)
				.toList();
	}

	@Override
	public List<ChunkEmbedding> findCandidates(Collection<Long> tenantIds, Collection<Long> documentIds, int maxChunksPerDoc,
			String embeddingModel, Collection<Long> excludedChunkIds) {

		String sql = buildRankedCandidatesSql(excludedChunkIds);

		@SuppressWarnings("unchecked")
		NativeQuery<ChunkEmbeddingEntity> q = em.createNativeQuery(sql, ChunkEmbeddingEntity.class)
				.setParameter("embeddingModel", embeddingModel)
				.setParameter("maxChunks", maxChunksPerDoc).unwrap(NativeQuery.class);

		q.setParameterList("documentIds", documentIds);
		q.setParameterList("tenantIds", tenantIds);
		if (!excludedChunkIds.isEmpty()) {
			q.setParameterList("excludedChunkIds", excludedChunkIds);
		}

		List<ChunkEmbeddingEntity> candidates = q.getResultList();
		if (candidates.isEmpty()) {
			return List.of();
		}

		return candidates.stream().map(mapper::toDomain).toList();
	}

	/**
	 * IVFFlat probes for {@link #findNearest}. Equal to the index's {@code lists}
	 * (100, see the pgvector migration), which makes the search exact. With the
	 * default of 1 probe the index only scans one list and, combined with the
	 * tenant/model/document filter, can return far fewer rows than requested.
	 */
	private static final int EXACT_SEARCH_PROBES = 100;

	private static final String NEAREST_SQL = """
			SELECT ce.id, ce.tenant_id, ce.topic_id, ce.document_id, ce.document_version, ce.section_id,
			       ce.chunk_id, ce.chunk_checksum, ce.embedding_model, ce.embedding,
			       ce.created_at, ce.created_by, ce.updated_at, ce.updated_by
			FROM chunk_embeddings ce
			WHERE ce.tenant_id IN (:tenantIds)
			  AND ce.embedding_model = :embeddingModel
			  AND ce.document_id IN (:documentIds)
			ORDER BY ce.embedding <=> CAST(:query AS vector)
			LIMIT :limit
			""";

	/**
	 * Avoid repeats: returns the closest unused and the closest used chunks in one query, up to {@code :limit} of each.
	 * <ol>
	 * <li>{@code nearest}: the distance of every chunk in scope to the focus.
	 * <li>{@code ranked}: splits them into two groups, used ({@code chunk_id IN (:usedChunkIds)}) and unused, and numbers
	 * each group from its closest chunk on ({@code rn}).
	 * <li>Keeps the first {@code :limit} of each group and returns all of them together, the closest first.
	 * </ol>
	 */
	private static final String NEAREST_UNUSED_AND_USED_SQL = """
			SELECT ranked.id, ranked.tenant_id, ranked.topic_id, ranked.document_id, ranked.document_version,
			       ranked.section_id, ranked.chunk_id, ranked.chunk_checksum, ranked.embedding_model, ranked.embedding,
			       ranked.created_at, ranked.created_by, ranked.updated_at, ranked.updated_by
			FROM (
			    SELECT nearest.*,
			           row_number() OVER (PARTITION BY nearest.chunk_id IN (:usedChunkIds) ORDER BY nearest.distance) AS rn
			    FROM (
			        SELECT ce.*, ce.embedding <=> CAST(:query AS vector) AS distance
			        FROM chunk_embeddings ce
			        WHERE ce.tenant_id IN (:tenantIds)
			          AND ce.embedding_model = :embeddingModel
			          AND ce.document_id IN (:documentIds)
			    ) nearest
			) ranked
			WHERE ranked.rn <= :limit
			ORDER BY ranked.distance
			""";

	@Override
	@Transactional(transactionManager = "vectorTransactionManager", readOnly = true)
	public List<ChunkEmbedding> findNearest(Collection<Long> tenantIds, Collection<Long> documentIds, float[] queryEmbedding,
			String embeddingModel, int limit, Collection<Long> usedChunkIds) {
		// Only for this transaction (is_local = true), so other queries keep their settings.
		em.createNativeQuery("SELECT set_config('ivfflat.probes', :probes, true)")
				.setParameter("probes", String.valueOf(EXACT_SEARCH_PROBES)).getSingleResult();

		String sql = usedChunkIds.isEmpty() ? NEAREST_SQL : NEAREST_UNUSED_AND_USED_SQL;

		@SuppressWarnings("unchecked")
		NativeQuery<ChunkEmbeddingEntity> q = em.createNativeQuery(sql, ChunkEmbeddingEntity.class)
				.setParameter("embeddingModel", embeddingModel)
				.setParameter("query", toVectorLiteral(queryEmbedding)).setParameter("limit", limit)
				.unwrap(NativeQuery.class);
		q.setParameterList("documentIds", documentIds);
		q.setParameterList("tenantIds", tenantIds);
		if (!usedChunkIds.isEmpty()) {
			q.setParameterList("usedChunkIds", usedChunkIds);
		}

		return q.getResultList().stream().map(mapper::toDomain).toList();
	}

	/** pgvector's text form: {@code [0.1,0.2,...]}. */
	static String toVectorLiteral(float[] vector) {
		StringBuilder sb = new StringBuilder(vector.length * 12).append('[');
		for (int i = 0; i < vector.length; i++) {
			if (i > 0) {
				sb.append(',');
			}
			sb.append(vector[i]);
		}
		return sb.append(']').toString();
	}

	@Override
	@Transactional(transactionManager = "vectorTransactionManager", readOnly = true)
	public List<EmbeddingModelCount> countByEmbeddingModel() {
		@SuppressWarnings("unchecked")
		List<Object[]> rows = em.createNativeQuery("""
				SELECT embedding_model, count(*), count(DISTINCT document_id)
				FROM chunk_embeddings
				GROUP BY embedding_model
				ORDER BY embedding_model
				""").getResultList();
		return rows.stream().map(r -> new EmbeddingModelCount((String) r[0], ((Number) r[1]).longValue(),
				((Number) r[2]).longValue())).toList();
	}

	/**
	 * Returns chunk counts per document within the active scope.
	 *
	 * Scope filters: - tenant_id IN (:tenantIds) - embedding_model - document_id IN (:documentIds) - chunk_id NOT IN
	 * (:excludedChunkIds), if there are any
	 *
	 * This is used to calculate per-document quotas (balanced selection).
	 */
	@Override
	public List<DocChunkCount> loadDocChunkCounts(Collection<Long> tenantIds, String embeddingModel,
			Collection<Long> documentIds, Collection<Long> excludedChunkIds) {

		String sql = """
				SELECT ce.document_id, count(*) AS cnt
				FROM chunk_embeddings ce
				WHERE ce.tenant_id IN (:tenantIds)
				  AND ce.embedding_model = :embeddingModel
				  AND ce.document_id IN (:documentIds)
				  %s
				GROUP BY ce.document_id
				""".formatted(exclusion(excludedChunkIds));

		NativeQuery<?> q = em.createNativeQuery(sql)
				.setParameter("embeddingModel", embeddingModel).unwrap(NativeQuery.class);

		q.setParameterList("documentIds", documentIds);
		q.setParameterList("tenantIds", tenantIds);
		if (!excludedChunkIds.isEmpty()) {
			q.setParameterList("excludedChunkIds", excludedChunkIds);
		}

		@SuppressWarnings("unchecked")
		List<Object[]> rows = (List<Object[]>) q.getResultList();

		List<DocChunkCount> out = new ArrayList<>(rows.size());
		for (Object[] r : rows) {
			Long docId = ((Number) r[0]).longValue();
			long cnt = ((Number) r[1]).longValue();
			out.add(new DocChunkCount(docId, cnt));
		}
		return out;
	}

	/**
	 * Avoid repeats: leaves the used chunks out of the balanced queries. The condition itself is left out when there is
	 * nothing to exclude, because an empty {@code NOT IN ()} is not valid SQL.
	 */
	private static String exclusion(Collection<Long> excludedChunkIds) {
		return excludedChunkIds.isEmpty() ? "" : "AND ce.chunk_id NOT IN (:excludedChunkIds)";
	}

	/**
	 * SQL that returns up to :maxChunks random candidate rows per document, using a
	 * window function.
	 *
	 * Mechanics: - row_number() partitions by document_id and randomizes within
	 * each partition - rn <= :maxChunks caps fetched rows per document
	 *
	 * This keeps DB work bounded and avoids pulling the entire embeddings table.
	 *
	 * IMPORTANT: - parameter names must match code: :tenantIds, :embeddingModel,
	 * :documentIds, :maxChunks and, if there are any, :excludedChunkIds
	 */
	private String buildRankedCandidatesSql(Collection<Long> excludedChunkIds) {
		return """
				WITH ranked AS (
				    SELECT ce.*,
				           row_number() OVER (PARTITION BY ce.document_id ORDER BY random()) AS rn
				    FROM chunk_embeddings ce
				    WHERE ce.tenant_id IN (:tenantIds)
				      AND ce.embedding_model = :embeddingModel
				      AND ce.document_id IN (:documentIds)
				      %s
				)
				SELECT
					ranked.id,
					ranked.tenant_id,
					ranked.topic_id,
					ranked.document_id,
					ranked.document_version,
					ranked.section_id,
					ranked.chunk_id,
					ranked.chunk_checksum,
					ranked.embedding_model,
					ranked.embedding,
					ranked.created_at,
					ranked.created_by,
					ranked.updated_at,
					ranked.updated_by
				FROM ranked
				WHERE ranked.rn <= :maxChunks
				""".formatted(exclusion(excludedChunkIds));
	}
}
