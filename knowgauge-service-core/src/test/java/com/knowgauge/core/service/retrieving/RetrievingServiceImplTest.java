package com.knowgauge.core.service.retrieving;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.DocChunkCount;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.port.embedding.EmbeddingService;
import com.knowgauge.core.port.vectorstore.VectorStore;
import com.knowgauge.core.service.usage.TokenUsageRecorder;

/** FOCUSED coverage and avoiding repeats. Vectors are 2D, so each chunk sits at an exact cosine distance from the query (1, 0). */
class RetrievingServiceImplTest {

	private static final long TENANT = 1L;
	private static final List<Long> DOCS = List.of(10L, 20L);
	private static final String MODEL = "text-embedding-3-small";
	private static final float[] QUERY = { 1f, 0f };

	private VectorStore vectorStore;
	private EmbeddingService embeddingService;
	private FocusedRetrievalProperties properties;
	private RetrievingServiceImpl service;

	@BeforeEach
	void setUp() {
		vectorStore = mock(VectorStore.class);
		embeddingService = mock(EmbeddingService.class);
		when(embeddingService.modelName()).thenReturn(MODEL);
		when(embeddingService.embed("on-call rotation")).thenReturn(new EmbeddingService.Embedded(List.of(QUERY), 3));
		properties = new FocusedRetrievalProperties(); // max distance 0.65, gap 0.20
		service = new RetrievingServiceImpl(vectorStore, embeddingService, properties, mock(TokenUsageRecorder.class));
	}

	@Test
	void keepsOnlyChunksCloseToTheBestMatch() {
		givenNearest(chunk(1, 0.30), chunk(2, 0.40), chunk(3, 0.48), chunk(4, 0.53), chunk(5, 0.62));

		assertThat(focused(40)).extracting(ChunkEmbedding::getChunkId).containsExactly(1L, 2L, 3L);
	}

	@Test
	void neverUsesChunksBeyondTheMaximumDistance() {
		givenNearest(chunk(1, 0.60), chunk(2, 0.64), chunk(3, 0.70));

		assertThat(focused(40)).extracting(ChunkEmbedding::getChunkId).containsExactly(1L, 2L);
	}

	@Test
	void anUncoveredFocusYieldsNoChunks() {
		givenNearest(chunk(1, 0.75), chunk(2, 0.80));

		assertThat(focused(40)).isEmpty();
	}

	@Test
	void usesAtMostTheRequestedLimit() {
		givenNearest(chunk(1, 0.30), chunk(2, 0.31), chunk(3, 0.32));

		assertThat(focused(2)).extracting(ChunkEmbedding::getChunkId).containsExactly(1L, 2L);
	}

	@Test
	void takesIdenticalContentOnce() {
		ChunkEmbedding duplicate = chunk(2, 0.31);
		duplicate.setChunkChecksum("c1");
		givenNearest(chunk(1, 0.30), duplicate, chunk(3, 0.32));

		assertThat(focused(40)).extracting(ChunkEmbedding::getChunkId).containsExactly(1L, 3L);
	}

	@Test
	void asksTheVectorStoreForTwiceTheLimit() {
		givenNearest();

		focused(40);

		verify(vectorStore).findNearest(List.of(TENANT), DOCS, QUERY, MODEL, 85, Set.of());
		verify(vectorStore, never()).findCandidates(any(), any(), anyInt(), anyString(), anyCollection());
	}

	@Test
	void prefersUnusedChunksWithinTheDistanceOfTheClosestOneOfAll() {
		// The cut-off is 0.50, from the used chunk 1. Measured from chunk 3 it would be 0.60 and let chunk 4 in.
		givenNearest(chunk(1, 0.30), chunk(2, 0.35), chunk(3, 0.40), chunk(4, 0.55));

		assertThat(focused(40, Map.of(1L, List.of("Q1"), 2L, List.of("Q2")), 1))
				.extracting(ChunkEmbedding::getChunkId).containsExactly(3L);
		// One query, whose size doesn't depend on the number of used chunks
		verify(vectorStore).findNearest(List.of(TENANT), DOCS, QUERY, MODEL, 85, Set.of(1L, 2L));
		verifyNoMoreInteractions(vectorStore);
	}

	@Test
	void addsTheLeastUsedChunksUpToTheMinimumClosestFirstAmongEquals() {
		givenNearest(chunk(1, 0.30), chunk(2, 0.35), chunk(3, 0.40), chunk(4, 0.45), chunk(5, 0.70));

		assertThat(focused(40, Map.of(1L, List.of("Q1", "Q2"), 2L, List.of("Q3"), 4L, List.of("Q4"), 5L, List.of("Q5")),
				3)).extracting(ChunkEmbedding::getChunkId).containsExactly(3L, 2L, 4L);
	}

	@Test
	void usedChunksDontTakeThePlaceOfUnusedOnes() {
		givenNearest(chunk(1, 0.30), chunk(2, 0.31), chunk(3, 0.32), chunk(4, 0.33), chunk(5, 0.34));

		assertThat(focused(2, Map.of(1L, List.of("Q1"), 2L, List.of("Q2")), 1)).extracting(ChunkEmbedding::getChunkId)
				.containsExactly(3L, 4L);
	}

	@Test
	void addsUsedChunksOnlyWithinTheDistance() {
		givenNearest(chunk(1, 0.30), chunk(2, 0.45), chunk(3, 0.55));

		assertThat(focused(40, Map.of(1L, List.of("Q1"), 2L, List.of("Q2"), 3L, List.of("Q3")), 3))
				.extracting(ChunkEmbedding::getChunkId).containsExactly(1L, 2L);
	}

	@Test
	void balancedTestsLeaveOutUsedChunks() {
		Set<Long> used = Set.of(1L);
		givenBalanced(used, chunk(2, 0), chunk(3, 0));

		assertThat(balanced(Map.of(1L, List.of("Q1")), 2)).extracting(ChunkEmbedding::getChunkId)
				.containsExactlyInAnyOrder(2L, 3L);
		verify(vectorStore, never()).findByTenantIdAndChunkIdInAndEmbeddingModel(any(), any(), anyString());
	}

	@Test
	void balancedTestsAddTheLeastUsedChunksUpToTheMinimum() {
		Map<Long, List<String>> used = Map.of(1L, List.of("Q1", "Q2"), 3L, List.of("Q3"), 4L, List.of("Q4", "Q5", "Q6"));
		givenBalanced(used.keySet(), chunk(2, 0));
		when(vectorStore.findByTenantIdAndChunkIdInAndEmbeddingModel(TENANT, List.of(3L, 1L), MODEL))
				.thenReturn(List.of(chunk(1, 0), chunk(3, 0)));

		assertThat(balanced(used, 2)).extracting(ChunkEmbedding::getChunkId).containsExactly(2L, 3L);
	}

	@Test
	void whenEveryChunkIsUsedTheLeastUsedOnesAreLoadedInPortions() {
		Map<Long, List<String>> used = Map.of(1L, List.of("Q1", "Q2"), 3L, List.of("Q3"), 4L, List.of("Q4", "Q5", "Q6"));
		// Chunk 3 has no embedding, so the next portion is needed. Chunk 4 is never loaded.
		when(vectorStore.findByTenantIdAndChunkIdInAndEmbeddingModel(TENANT, List.of(1L), MODEL))
				.thenReturn(List.of(chunk(1, 0)));

		assertThat(balanced(used, 1)).extracting(ChunkEmbedding::getChunkId).containsExactly(1L);
		verify(vectorStore, never()).findByTenantIdAndChunkIdInAndEmbeddingModel(TENANT, List.of(4L), MODEL);
	}

	@Test
	void needsAFocusText() {
		assertThatThrownBy(() -> service.retrieveTop(List.of(TENANT), DOCS, 5, TestCoverageMode.FOCUSED, " ", Map.of(), 1))
				.isInstanceOf(IllegalArgumentException.class).hasMessageContaining("focus text");
		verify(embeddingService, never()).embed(anyString());
	}

	@Test
	void cosineDistanceMatchesPgvector() {
		assertThat(RetrievingServiceImpl.cosineDistance(QUERY, QUERY)).isCloseTo(0.0, within(1e-6));
		assertThat(RetrievingServiceImpl.cosineDistance(QUERY, new float[] { 0f, 1f })).isCloseTo(1.0, within(1e-6));
		assertThat(RetrievingServiceImpl.cosineDistance(QUERY, vector(0.4))).isCloseTo(0.4, within(1e-6));
	}

	private List<ChunkEmbedding> focused(int limit) {
		return focused(limit, Map.of(), 1);
	}

	private List<ChunkEmbedding> focused(int limit, Map<Long, List<String>> usedChunks, int minimum) {
		return service.retrieveTop(List.of(TENANT), DOCS, limit, TestCoverageMode.FOCUSED, "on-call rotation",
				usedChunks, minimum);
	}

	private List<ChunkEmbedding> balanced(Map<Long, List<String>> usedChunks, int minimum) {
		return service.retrieveTop(List.of(TENANT), DOCS, 40, TestCoverageMode.BALANCED_PER_DOC_CHUNKS, null,
				usedChunks, minimum);
	}

	/** Document 10 holds the given chunks, besides the excluded ones. */
	private void givenBalanced(Set<Long> excluded, ChunkEmbedding... chunks) {
		when(vectorStore.loadDocChunkCounts(List.of(TENANT), MODEL, DOCS, excluded))
				.thenReturn(List.of(new DocChunkCount(10L, chunks.length)));
		when(vectorStore.findCandidates(List.of(TENANT), DOCS, 40, MODEL, excluded))
				.thenReturn(List.of(chunks));
	}

	/** The store returns the given chunks, nearest first. */
	private void givenNearest(ChunkEmbedding... chunks) {
		when(vectorStore.findNearest(eq(List.of(TENANT)), eq(DOCS), eq(QUERY), eq(MODEL), anyInt(), anyCollection()))
				.thenReturn(List.of(chunks));
	}

	private static ChunkEmbedding chunk(long chunkId, double distance) {
		return ChunkEmbedding.builder().chunkId(chunkId).documentId(10L).chunkChecksum("c" + chunkId)
				.embedding(vector(distance)).build();
	}

	/** A unit vector at the given cosine distance from (1, 0). */
	private static float[] vector(double distance) {
		double cos = 1 - distance;
		return new float[] { (float) cos, (float) Math.sqrt(1 - cos * cos) };
	}
}
