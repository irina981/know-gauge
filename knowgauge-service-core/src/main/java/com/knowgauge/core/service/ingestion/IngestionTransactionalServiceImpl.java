package com.knowgauge.core.service.ingestion;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.DocumentChunk;
import com.knowgauge.core.port.repository.DocumentChunkRepository;
import com.knowgauge.core.port.vectorstore.VectorStore;
import com.knowgauge.core.service.content.DocumentService;

@Service
@Transactional
public class IngestionTransactionalServiceImpl {

	private final DocumentService documentService;
	private final DocumentChunkRepository documentChunkRepository;
	private final VectorStore vectorStore;

	public IngestionTransactionalServiceImpl(DocumentService documentService,
			DocumentChunkRepository documentChunkRepository, VectorStore chunkEmbeddingRepository) {
		this.documentService = documentService;
		this.documentChunkRepository = documentChunkRepository;
		this.vectorStore = chunkEmbeddingRepository;
	}

	/**
	 * Status updates should commit independently of the main ingestion flow.
	 */
	/** @return false if the document is not INGESTING any more (recovery failed it meanwhile, ADR020) */
	public boolean markIngested(Long documentId) {
		return documentService.markIngested(documentId) == 1;
	}

	public void markFailed(Long documentId, String errorMessage) {
		documentService.markFailed(documentId, errorMessage);
	}

	/**
	 * Claims the document for ingestion: moves it from UPLOADED or FAILED to
	 * INGESTING. Returns false if another caller already claimed it.
	 */
	public boolean markIngesting(Long documentId) {
		return documentService.markIngesting(documentId) == 1;
	}

	/**
	 * Atomically replaces all chunks (and embeddings) for a document version.
	 */
	public List<DocumentChunk> persistChunks(Long tenantId, Long documentId, Integer documentVersion,
			List<DocumentChunk> chunks, String embeddingModel) {

		// Delete old chunks first
		documentChunkRepository.deleteByTenantIdAndDocumentIdAndDocumentVersion(tenantId, documentId, documentVersion);

		// Persist new chunks
		List<DocumentChunk> savedChunks = documentChunkRepository.saveAll(chunks);

		return savedChunks;
	}
}
