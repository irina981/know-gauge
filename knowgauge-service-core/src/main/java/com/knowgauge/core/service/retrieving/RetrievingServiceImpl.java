package com.knowgauge.core.service.retrieving;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.DocChunkCount;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.port.embedding.EmbeddingService;
import com.knowgauge.core.port.vectorstore.VectorStore;
import com.knowgauge.core.service.usage.TokenUsageRecorder;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class RetrievingServiceImpl implements RetrievingService {
	private static final int MAX_LOGGED_CHUNK_IDS = 50;

	private final VectorStore vectorStore;
	private final EmbeddingService embeddingService;
	private final FocusedRetrievalProperties focused;
	private final TokenUsageRecorder tokenUsage;

	public RetrievingServiceImpl(VectorStore vectorStore, EmbeddingService embeddingService,
			FocusedRetrievalProperties focused, TokenUsageRecorder tokenUsage) {
		this.tokenUsage = tokenUsage;
		this.vectorStore = vectorStore;
		this.embeddingService = embeddingService;
		this.focused = focused;
	}

	@Override
	public List<ChunkEmbedding> retrieveTop(Collection<Long> tenantIds, Collection<Long> documentIds, int limit,
			TestCoverageMode coverageMode, String focusQuery, Map<Long, List<String>> usedChunks, int minimum) {
		// =========================
		// Step 0: Validate inputs
		// =========================
		// tenantIds are mandatory for isolation.
		// limit<=0 returns empty.
		// empty documentIds means "no corpus scope" -> return empty (no candidates).
		if (tenantIds == null || tenantIds.isEmpty()) {
			throw new IllegalArgumentException("tenantIds must not be empty");
		}
		if (limit <= 0) {
			return List.of();
		}
		if (documentIds == null || documentIds.isEmpty()) {
			return List.of();
		}

		logUsedChunks(usedChunks.keySet());

		// =========================
		// Step 1: FOCUSED is a similarity search, not balanced sampling
		// =========================
		if (coverageMode == TestCoverageMode.FOCUSED) {
			return retrieveFocused(tenantIds, documentIds, limit, focusQuery, usedChunks, minimum);
		}
		// Avoid repeats: first sample as if the used chunks did not exist (the SQL leaves them out) ...
		List<ChunkEmbedding> unused = retrieveBalanced(tenantIds, documentIds, limit, coverageMode,
				usedChunks.keySet());
		// ... and add used ones only when that gives fewer chunks than the test needs.
		if (unused.size() >= minimum || usedChunks.isEmpty()) {
			return unused;
		}
		return addLeastUsed(unused, tenantIds, usedChunks, minimum);
	}

	private List<ChunkEmbedding> retrieveBalanced(Collection<Long> tenantIds, Collection<Long> documentIds, int limit,
			TestCoverageMode coverageMode, Collection<Long> excludedChunkIds) {
		// =========================
		// Step 2: Determine embedding model used in the vector store
		// =========================
		// IMPORTANT:
		// - generationModel (LLM) != embeddingModel (vector space model)
		// - embeddings are comparable only within the same embedding_model
		String embeddingModel = embeddingService.modelName();

		// =========================
		// Step 3: Discover corpus shape (chunks per document in scope)
		// =========================
		// We need doc-level chunk counts because "balanced" selection depends on:
		// - how many documents exist in the scope
		// - how large each document is (chunk volume)
		//
		// Example: one 100-page doc + many 3-page docs:
		// - PER_DOC may under-represent the big doc
		// - PER_DOC_CHUNKS keeps proportional representation
		List<DocChunkCount> docCounts = vectorStore.loadDocChunkCounts(tenantIds, embeddingModel, documentIds,
				excludedChunkIds);
		if (docCounts.isEmpty()) {
			return List.of();
		}

		// =========================
		// Step 4: Compute per-document quotas (allocation)
		// =========================
		// For each document: documentId -> maxChunks allowed from that doc.
		//
		// BALANCED_PER_DOCS:
		// - each document gets roughly ceil(limit/docCount)
		//
		// BALANCED_PER_DOC_CHUNKS:
		// - quotas proportional to each document's chunkCount
		// - rounding drift is corrected so total allocated ~= limit
		Map<Long, Integer> maxChunksPerDocumentMap = calculateMaxChunksPerDocument(docCounts, limit, coverageMode);

		// Max quota among all documents; used to over-fetch bounded candidates per doc.
		int maxChunksPerDoc = maxChunksPerDocumentMap.values().stream().mapToInt(Integer::intValue).max().orElse(0);
		if (maxChunksPerDoc <= 0) {
			return List.of();
		}

		// =========================
		// Step 5: Fetch ranked candidates from DB (bounded per-doc sampling)
		// =========================
		// Over-fetch up to 'maxChunks' candidates per document using:
		// row_number() OVER (PARTITION BY document_id ORDER BY random())
		//
		// This prevents pulling all embeddings for huge documents.
		// Final per-document quotas are applied in memory.
		List<ChunkEmbedding> candidates = vectorStore.findCandidates(tenantIds, documentIds, maxChunksPerDoc, embeddingModel,
				excludedChunkIds);

		// =========================
		// Step 6: Final selection in memory (apply quotas + dedupe + limit)
		// =========================
		// - shuffle candidates to mix documents
		// - enforce per-doc quota
		// - dedupe by chunk_checksum (prevents identical content dominating)
		// - stop at requested limit
		Map<Long, Integer> usedPerDoc = new HashMap<>();
		Set<String> seenChecksums = new HashSet<>();
		List<ChunkEmbedding> result = new ArrayList<>(limit);

		// Shuffle to mix docs; prevents taking all candidates from the same doc early
		// due to list ordering.
		List<ChunkEmbedding> shuffledCandidates = new ArrayList<>(candidates);
		Collections.shuffle(shuffledCandidates);

		for (ChunkEmbedding e : shuffledCandidates) {

			if (result.size() >= limit) {
				break;
			}

			Long docId = e.getDocumentId();

			// Document budget (max allowed chunks)
			int maxChunksForDoc = maxChunksPerDocumentMap.getOrDefault(docId, 0);
			if (maxChunksForDoc <= 0) {
				continue;
			}

			// How many have we already taken from this document?
			int used = usedPerDoc.getOrDefault(docId, 0);
			if (used >= maxChunksForDoc) {
				continue;
			}

			// Dedupe: identical content should not dominate the selection.
			String checksum = e.getChunkChecksum();
			if (checksum != null && !seenChecksums.add(checksum)) {
				continue;
			}

			usedPerDoc.put(docId, used + 1);
			result.add(e);
		}

		return result;
	}

	/**
	 * FOCUSED coverage: embeds the focus text with the same model as the chunks and
	 * returns only the chunks that are about it, nearest first. A chunk counts when
	 * it is at most {@code maxGapToBest} further away than the closest chunk and no
	 * further than {@code maxDistance}. At most {@code limit} are used, the same
	 * limit as for the balanced modes (it grows with the question count). So a
	 * narrow focus yields few chunks instead of being padded with unrelated ones,
	 * and a focus the material does not cover yields none. There is no
	 * per-document balancing: the focus decides which documents contribute.
	 * Identical content (same checksum) is taken once. Used chunks are skipped,
	 * but the closest chunk is the closest of all, used or not, so that later tests
	 * don't drift away from the focus. When fewer than {@code minimum} unused chunks
	 * are found, the least used ones are added up to it, the closest first among those
	 * used equally often.
	 */
	private List<ChunkEmbedding> retrieveFocused(Collection<Long> tenantIds, Collection<Long> documentIds, int limit,
			String focusQuery, Map<Long, List<String>> usedChunks, int minimum) {
		if (focusQuery == null || focusQuery.isBlank()) {
			throw new IllegalArgumentException("FOCUSED coverage needs a focus text to search for.");
		}
		String embeddingModel = embeddingService.modelName();
		EmbeddingService.Embedded embedded = embeddingService.embed(focusQuery);
		tokenUsage.recordEmbedding(embeddingModel, embedded.tokens());
		float[] queryEmbedding = embedded.vector();
		int wanted = limit;

		// A few extra rows make up for duplicates; the distance cut-off below decides the rest. Used chunks don't
		// take the place of unused ones: the store returns up to this many of each.
		List<ChunkEmbedding> nearest = vectorStore.findNearest(tenantIds, documentIds, queryEmbedding, embeddingModel,
				wanted * 2 + 5, usedChunks.keySet());
		if (nearest.isEmpty()) {
			return List.of();
		}
		double best = cosineDistance(queryEmbedding, nearest.get(0).getEmbedding());
		double cutOff = Math.min(best + focused.getMaxGapToBest(), focused.getMaxDistance());

		Set<String> seenChecksums = new HashSet<>();
		List<ChunkEmbedding> result = new ArrayList<>(wanted);
		List<ChunkEmbedding> used = new ArrayList<>();
		List<String> distances = new ArrayList<>();
		for (ChunkEmbedding e : nearest) {
			double distance = cosineDistance(queryEmbedding, e.getEmbedding());
			if (distance > cutOff) {
				break;
			}
			// Avoid repeats: put used chunks aside, they are only needed if there are too few unused ones
			if (usedChunks.containsKey(e.getChunkId())) {
				used.add(e);
				continue;
			}
			if (result.size() >= wanted) {
				continue;
			}
			String checksum = e.getChunkChecksum();
			if (checksum != null && !seenChecksums.add(checksum)) {
				continue;
			}
			result.add(e);
			distances.add(e.getChunkId() + "=" + String.format(java.util.Locale.ROOT, "%.3f", distance));
		}
		log.info("Focused retrieval: {} chunks within cosine distance {} (closest {}, at most {}): [{}]",
				result.size(), String.format(java.util.Locale.ROOT, "%.3f", cutOff),
				String.format(java.util.Locale.ROOT, "%.3f", best), wanted, String.join(", ", distances));
		// Avoid repeats: too few unused chunks, so add used ones up to the minimum, the ones with the fewest questions
		// first. All of them are within the cut-off, because the loop above stopped there.
		if (result.size() < minimum && !used.isEmpty()) {
			int unused = result.size();
			used.sort(Comparator.comparingInt(e -> usedChunks.get(e.getChunkId()).size())); // stable: closest first
			addUpTo(minimum, result, used);
			logLeastUsedAdded(unused, result.size(), minimum);
		}
		return result;
	}

	/**
	 * Adds the used chunks that the fewest questions were written from, up to {@code minimum}. Those used equally
	 * often come in random order. They are loaded in small portions, because there can be many more than needed.
	 */
	private List<ChunkEmbedding> addLeastUsed(List<ChunkEmbedding> unused, Collection<Long> tenantIds,
			Map<Long, List<String>> usedChunks, int minimum) {
		// Shuffle, then sort by the number of questions: the sort keeps the random order of chunks with the same number
		List<Long> leastUsed = new ArrayList<>(usedChunks.keySet());
		Collections.shuffle(leastUsed);
		leastUsed.sort(Comparator.comparingInt(id -> usedChunks.get(id).size()));

		List<ChunkEmbedding> result = new ArrayList<>(unused);
		for (int from = 0; from < leastUsed.size() && result.size() < minimum; from += minimum) {
			List<Long> portion = leastUsed.subList(from, Math.min(from + minimum, leastUsed.size()));
			List<ChunkEmbedding> used = new ArrayList<>();
			for (Long tenantId : tenantIds) {
				used.addAll(vectorStore.findByTenantIdAndChunkIdInAndEmbeddingModel(tenantId, portion,
						embeddingService.modelName()));
			}
			// The store returns them in any order: back to least used first
			used.sort(Comparator.comparingInt(e -> portion.indexOf(e.getChunkId())));
			addUpTo(minimum, result, used);
		}
		logLeastUsedAdded(unused.size(), result.size(), minimum);
		return result;
	}

	/** Adds chunks in the given order until there are {@code minimum}. Identical content is taken once. */
	private static void addUpTo(int minimum, List<ChunkEmbedding> result, List<ChunkEmbedding> candidates) {
		Set<String> seenChecksums = new HashSet<>();
		result.forEach(e -> seenChecksums.add(e.getChunkChecksum()));
		for (ChunkEmbedding e : candidates) {
			if (result.size() >= minimum) {
				return;
			}
			if (e.getChunkChecksum() == null || seenChecksums.add(e.getChunkChecksum())) {
				result.add(e);
			}
		}
	}

	/** The SQL log shows only ? for the ids. */
	private static void logUsedChunks(Collection<Long> chunkIds) {
		if (log.isDebugEnabled() && !chunkIds.isEmpty()) {
			log.debug("Avoid repeats: {} used chunks{}: {}", chunkIds.size(),
					chunkIds.size() > MAX_LOGGED_CHUNK_IDS ? ", the first " + MAX_LOGGED_CHUNK_IDS : "",
					chunkIds.stream().sorted().limit(MAX_LOGGED_CHUNK_IDS).toList());
		}
	}

	private static void logLeastUsedAdded(int unused, int total, int minimum) {
		log.info("Avoid repeats: only {} unused chunks found, added the {} least used ones (at least {} needed)", unused,
				total - unused, minimum);
	}

	/** 1 - cosine similarity, as pgvector's {@code <=>} operator. */
	static double cosineDistance(float[] a, float[] b) {
		if (a == null || b == null || a.length != b.length) {
			return 2.0; // not comparable: treat as far away
		}
		double dot = 0;
		double normA = 0;
		double normB = 0;
		for (int i = 0; i < a.length; i++) {
			dot += a[i] * b[i];
			normA += a[i] * a[i];
			normB += b[i] * b[i];
		}
		return normA == 0 || normB == 0 ? 2.0 : 1 - dot / (Math.sqrt(normA) * Math.sqrt(normB));
	}

	/**
	 * Calculates how many chunks EACH document is allowed to contribute to the
	 * final result.
	 *
	 * Output: documentId -> maxChunksFromThatDocument
	 *
	 * Strategies: - BALANCED_PER_DOCS: Each document gets roughly
	 * ceil(limit/docCount). Maximizes diversity across docs.
	 *
	 * - BALANCED_PER_DOC_CHUNKS: Each document quota is proportional to its
	 * available chunk volume. Handles uneven document sizes better.
	 *
	 * Notes: - Some documents may end up with 0 quota after proportional rounding
	 * (small docs). - Rounding drift is corrected so total allocated ~= limit.
	 */
	private Map<Long, Integer> calculateMaxChunksPerDocument(List<DocChunkCount> docCounts, int limit,
			TestCoverageMode mode) {

		Map<Long, Integer> maxChunksPerDocumentMap = new HashMap<>();

		int docN = docCounts.size();

		if (mode == TestCoverageMode.BALANCED_PER_DOCS) {
			int perDoc = (int) Math.ceil((double) limit / docN);
			perDoc = Math.max(1, Math.min(limit, perDoc));

			for (DocChunkCount dc : docCounts) {
				maxChunksPerDocumentMap.put(dc.documentId, perDoc);
			}
			return maxChunksPerDocumentMap;
		}

		// BALANCED_PER_DOC_CHUNKS (proportional to corpus size)
		long totalChunks = docCounts.stream().mapToLong(dc -> dc.chunkCount).sum();
		if (totalChunks <= 0) {
			return maxChunksPerDocumentMap;
		}

		// 1) Initial proportional allocation
		for (DocChunkCount dc : docCounts) {
			double share = (double) dc.chunkCount / (double) totalChunks;
			int q = (int) Math.round(share * limit);
			maxChunksPerDocumentMap.put(dc.documentId, Math.max(0, q));
		}

		// 2) Fix rounding drift (ensure total allocated ~= limit)
		int allocated = maxChunksPerDocumentMap.values().stream().mapToInt(Integer::intValue).sum();
		int diff = limit - allocated;

		// Under-allocation: distribute remaining slots to biggest documents first
		if (diff > 0) {
			List<DocChunkCount> sortedBySizeDesc = docCounts.stream()
					.sorted((a, b) -> Long.compare(b.chunkCount, a.chunkCount)).toList();

			for (DocChunkCount dc : sortedBySizeDesc) {
				if (diff == 0)
					break;
				maxChunksPerDocumentMap.put(dc.documentId, maxChunksPerDocumentMap.get(dc.documentId) + 1);
				diff--;
			}
		}

		// Over-allocation: remove slots from documents with largest current budgets
		// first
		if (diff < 0) {
			int toRemove = -diff;

			List<DocChunkCount> sortedByBudgetDesc = docCounts.stream()
					.sorted((a, b) -> Integer.compare(maxChunksPerDocumentMap.getOrDefault(b.documentId, 0),
							maxChunksPerDocumentMap.getOrDefault(a.documentId, 0)))
					.toList();

			for (DocChunkCount dc : sortedByBudgetDesc) {
				if (toRemove == 0)
					break;

				int cur = maxChunksPerDocumentMap.getOrDefault(dc.documentId, 0);
				if (cur > 0) {
					maxChunksPerDocumentMap.put(dc.documentId, cur - 1);
					toRemove--;
				}
			}
		}

		return maxChunksPerDocumentMap;
	}

}
