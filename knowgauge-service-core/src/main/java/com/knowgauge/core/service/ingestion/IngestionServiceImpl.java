package com.knowgauge.core.service.ingestion;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.DocumentIngestionConflictException;
import com.knowgauge.core.exception.PageLimitReachedException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.TokenLimitReachedException;
import com.knowgauge.core.model.Document;
import com.knowgauge.core.model.DocumentChunk;
import com.knowgauge.core.model.enums.DocumentStatus;
import com.knowgauge.core.port.documentparser.DocumentParser;
import com.knowgauge.core.port.embedding.EmbeddingService;
import com.knowgauge.core.service.chunking.ChunkingPolicy;
import com.knowgauge.core.service.chunking.ChunkingService;
import com.knowgauge.core.service.content.ContentScope;
import com.knowgauge.core.service.content.DocumentService;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.service.usage.TokenUsageRecorder;
import com.knowgauge.core.service.usage.UsagePayer;
import com.knowgauge.core.service.usage.UsageService;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class IngestionServiceImpl implements IngestionService {

	static final String MDC_DOCUMENT_ID = "documentId";

	private final List<DocumentParser> pageExtractionServices;
	private final ChunkingService chunkingService;
	private final EmbeddingService embeddingService;
	private final DocumentService documentService;
	private final IngestionTransactionalServiceImpl ingestionTransactionalService;
	private final IngestionVectorTransactionalServiceImpl ingestionVectorTransactionalService;
	private final ChunkingPolicy chunkingPolicy;
	private final ExecutionContext executionContext;
	private final ContentScope contentScope;
	private final UsageService usageService;
	private final TokenUsageRecorder tokenUsage;
	private final UsagePayer usagePayer;
	private final TenantSettingsService tenantSettings;

	public IngestionServiceImpl(List<DocumentParser> pageExtractionServices,
			ChunkingService chunkingService, DocumentService documentService,
			IngestionTransactionalServiceImpl ingestionTransactionalService, EmbeddingService embeddingService, IngestionVectorTransactionalServiceImpl ingestionVectorTransactionalService, ChunkingPolicy chunkingPolicy,
			ExecutionContext executionContext, ContentScope contentScope, UsageService usageService,
			TokenUsageRecorder tokenUsage, UsagePayer usagePayer, TenantSettingsService tenantSettings) {
		this.tenantSettings = tenantSettings;
		this.usageService = usageService;
		this.tokenUsage = tokenUsage;
		this.usagePayer = usagePayer;
		this.pageExtractionServices = pageExtractionServices;
		this.chunkingService = chunkingService;
		this.embeddingService = embeddingService;
		this.documentService = documentService;
		this.ingestionTransactionalService = ingestionTransactionalService;
		this.ingestionVectorTransactionalService = ingestionVectorTransactionalService;
		this.chunkingPolicy = chunkingPolicy;
		this.executionContext = executionContext;
		this.contentScope = contentScope;
	}

	@Override
	public void ingest(Long documentId) {
		// documentId in the log context (MDC), so structured logs can be filtered by it
		try (MDC.MDCCloseable mdc = MDC.putCloseable(MDC_DOCUMENT_ID, String.valueOf(documentId))) {
			doIngest(documentId);
		}
	}

	private void doIngest(Long documentId) {
		log.info("*** Ingestion started for document: {}", documentId);
		
		// 1) Check if document exists and is in state of UPLADED
		Document document = documentService.get(documentId)
				.orElseThrow(() -> new ResourceNotFoundException("Document not found: " + documentId));

		if (document.getStatus() != DocumentStatus.UPLOADED && document.getStatus() != DocumentStatus.FAILED) {
			throw new IllegalArgumentException("Document not in UPLOADED nor FAILED state.");
		}

		// A library document may be read by everyone but ingested only by an application admin. The rest runs in
		// the document's tenant, which is where its status, chunks and embeddings live.
		contentScope.requireWritable(document.getTenantId(), "Document " + documentId);
		// Who pays is decided before that switch: never the library itself (ADR022).
		Optional<Long> payer = usagePayer.forDocument(document);
		executionContext.runAs(document.getTenantId(), executionContext.userId(), () -> ingestClaimed(document, payer));
	}

	private void ingestClaimed(Document document, Optional<Long> payer) {
		Long documentId = document.getId();

		Long tenantId = document.getTenantId();
		Long topicId = document.getTopicId();
		Integer documentVersion = document.getVersion();
		String embeddingModel = embeddingService.modelName();

		// 2) Claim the document: conditional update from UPLOADED/FAILED to INGESTING.
		// Fails if a concurrent request or the scheduled job claimed it first.
		if (!ingestionTransactionalService.markIngesting(documentId)) {
			throw new DocumentIngestionConflictException(documentId);
		}
		log.info("       Ingesting document {} - Status updated from {} to {}", documentId, document.getStatus(), DocumentStatus.INGESTING);

		// The monthly token limit of the tenant that pays (ADR019, ADR022). FAILED rather than left UPLOADED, so the scheduled job does not pick the
		// same documents again and again; ingesting it later works.
		try {
			payer.ifPresent(usageService::requireTokensLeft);
		} catch (TokenLimitReachedException ex) {
			ingestionTransactionalService.markFailed(documentId, ex.getMessage());
			throw ex;
		}

		try {
			List<String> pages;
			// 3) Load document content from storage
			try (InputStream in = documentService.download(documentId)) {
				// 4) Extract document text into pages
				DocumentParser pageExtractionService = getPageExtractionService(document.getContentType());
				pages = pageExtractionService.extractPages(in);
				log.info("   Ingesting document {} - Content extracted to {} pages.", documentId, pages.size());
			}
			requireAllowedPages(tenantId, pages.size());

			// 5) Split each page into chunks
			List<DocumentChunk> chunks = chunkingService.chunkDocument(tenantId, topicId, documentId, documentVersion, pages, chunkingPolicy);
			log.info("   Ingesting document {} - Pages devided into {} chunks.", documentId, chunks.size());

			// 6) Replace old chunks (if exist) with new ones in repository
			List<DocumentChunk> savedChunks = ingestionTransactionalService.persistChunks(tenantId, documentId, documentVersion, chunks, embeddingModel);
			log.info("   Ingesting document {} - {} chunks persisted", documentId, chunks.size());

			// 7) Generate embeddings for chunks
			log.info("   EmbeddingService impl = {}", embeddingService.getClass().getName());
			log.info("   Embedding model name = {}", embeddingService.modelName());
			EmbeddingService.Embedded embedded = embeddingService
					.embed(chunks.stream().map(chunk -> chunk.getChunkText()).toList());
			tokenUsage.recordDocumentEmbedding(payer.orElse(null), embeddingModel, embedded.tokens(), document);
			List<float[]> vectors = embedded.vectors();
			log.info("   Ingesting document {} - {} chunks embedded", documentId, chunks.size());
			
			// 8) Persist generated embeddings
			ingestionVectorTransactionalService.persistEmbeddings(tenantId, documentId, documentVersion, savedChunks, vectors, embeddingModel);
			log.info("   Ingesting document {} - {} embeddings persisted", documentId, chunks.size());

			// 9) Mark document as INGESTED
			if (ingestionTransactionalService.markIngested(documentId)) {
				log.info("      Ingesting document {} - Marked as {}", documentId, DocumentStatus.INGESTED);
			} else {
				log.warn("      Ingesting document {} - Finished too late: it is not INGESTING any more", documentId);
			}

		} catch (PageLimitReachedException ex) {
			ingestionTransactionalService.markFailed(documentId, ex.getMessage());
			throw ex;
		} catch (Exception ex) {
			// 10) Mark document as FAILED with error message persisted
			ingestionTransactionalService.markFailed(documentId,
					"Ingestion failed for document " + documentId + ": " + ex.getMessage());
			throw new RuntimeException("Ingestion failed for document " + documentId, ex);
		} 
		
		log.info("*** Ingestion ended for document: {}", documentId);
		
	}

	/** Before anything is stored or embedded. */
	private void requireAllowedPages(Long tenantId, int pages) {
		Integer limit = tenantSettings.limits(tenantId).pagesPerDocument();
		if (limit != null && pages > limit) {
			throw new PageLimitReachedException(String.format(Locale.ROOT,
					"This document has %,d pages, and documents may have at most %,d. Split it into smaller files.", pages,
					limit));
		}
	}

	private DocumentParser getPageExtractionService(String contentType) {
		return pageExtractionServices.stream().filter(service -> contentType.equals(service.contentType()))
				.findFirst()
				.orElseThrow(() -> new RuntimeException(String.format("Content type {} not supported", contentType)));
	}
}
