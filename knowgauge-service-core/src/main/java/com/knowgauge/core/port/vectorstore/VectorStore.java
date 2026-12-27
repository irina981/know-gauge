package com.knowgauge.core.port.vectorstore;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.DocChunkCount;
import com.knowgauge.core.model.EmbeddingModelCount;

public interface VectorStore {

	ChunkEmbedding save(ChunkEmbedding embedding);

	List<ChunkEmbedding> saveAll(List<ChunkEmbedding> embedding);

	Optional<ChunkEmbedding> findByTenantIdAndChunkIdAndEmbeddingModel(Long tenantId, Long chunkId,
			String embeddingModel);

	List<ChunkEmbedding> findByTenantIdAndChunkIdInAndEmbeddingModel(Long tenantId, Collection<Long> chunkIds,
			String embeddingModel);

	long deleteByTenantIdAndDocumentIdAndDocumentVersionAndEmbeddingModel(Long tenantId, Long documentId,
			Integer documentVersion, String embeddingModel);

	long deleteByTenantIdAndChunkId(Long tenantId, Long chunkId);

	/** Deletes all of the tenant's embeddings, of every embedding model (ADR021). */
	long deleteByTenantId(Long tenantId);

	/** Chunks per document, without the {@code excludedChunkIds}. */
	List<DocChunkCount> loadDocChunkCounts(Collection<Long> tenantIds, String embeddingModel, Collection<Long> documentIds,
			Collection<Long> excludedChunkIds);

	/** Chunk embeddings per embedding model, across all tenants (System settings page), by model name. */
	List<EmbeddingModelCount> countByEmbeddingModel();

	/** Up to {@code maxChunksPerDoc} random chunks per document, without the {@code excludedChunkIds}. */
	public List<ChunkEmbedding> findCandidates(Collection<Long> tenantIds, Collection<Long> documentIds, int maxChunksPerDoc,
			String embeddingModel, Collection<Long> excludedChunkIds);

	/**
	 * Similarity search for FOCUSED coverage: the chunks of the given documents
	 * closest to the query embedding (cosine distance), nearest first.
	 *
	 * @param queryEmbedding embedding of the focus text, made with {@code embeddingModel}
	 * @param limit          most unused chunks returned, and most used ones
	 * @param usedChunkIds   chunks that count as used. They are returned too, but don't take the place of unused ones
	 */
	List<ChunkEmbedding> findNearest(Collection<Long> tenantIds, Collection<Long> documentIds, float[] queryEmbedding,
			String embeddingModel, int limit, Collection<Long> usedChunkIds);
}
