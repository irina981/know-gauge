package com.knowgauge.core.service.testgeneration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.LongStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.knowgauge.core.service.usage.UsageService;
import org.mockito.ArgumentCaptor;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.exception.InsufficientContextException;
import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.DocumentChunk;
import com.knowgauge.core.model.TestQuestion;
import com.knowgauge.core.model.enums.AnswerCardinality;
import com.knowgauge.core.model.enums.OptionLetter;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.model.enums.TestDifficulty;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.port.repository.DocumentChunkRepository;
import com.knowgauge.core.port.repository.TestQuestionRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.service.retrieving.RetrievingService;
import com.knowgauge.core.service.testgeneration.QuestionBatchGenerator.BatchRequest;
import com.knowgauge.core.service.testgeneration.TestGenerationServiceImpl.ChunksContext;
import com.knowgauge.core.service.testgeneration.validation.TestDraftValidator;
import com.knowgauge.core.service.testgeneration.validation.TestQuestionValidator;
import com.knowgauge.core.support.ContentScopes;
import com.knowgauge.core.support.QuestionFixtures;
import com.knowgauge.core.service.settings.ConfigKeys;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.support.TenantSettings;

class TestGenerationServiceImplTest {

	private static final long TENANT = QuestionFixtures.TENANT;
	private static final long TEST_ID = QuestionFixtures.TEST_ID;

	private RetrievingService retrievingService;
	private DocumentChunkRepository chunkRepository;
	private TestQuestionRepository questionRepository;
	private QuestionBatchGenerator batchGenerator;
	private TestGenerationTransactionalServiceImpl tx;
	private TenantSettingsService tenantSettings;
	private TestGenerationServiceImpl service;

	@BeforeEach
	void setUp() {
		// No workspace values of its own unless a test says so: the system values (defaults below) apply.
		tenantSettings = mock(TenantSettingsService.class);
		when(tenantSettings.limits(any(Long.class))).thenReturn(com.knowgauge.core.model.TenantLimits.NONE);
		when(tenantSettings.ownValues(TENANT)).thenReturn(Map.of());
		retrievingService = mock(RetrievingService.class);
		chunkRepository = mock(DocumentChunkRepository.class);
		questionRepository = mock(TestQuestionRepository.class);
		batchGenerator = mock(QuestionBatchGenerator.class);
		tx = mock(TestGenerationTransactionalServiceImpl.class);
		TestDraftValidator draftValidator = mock(TestDraftValidator.class);
		ExecutionContext ctx = mock(ExecutionContext.class);
		when(ctx.tenantId()).thenReturn(TENANT);
		when(ctx.userId()).thenReturn(OptionalLong.of(42L));

		TestGenerationDefaultsProperties defaults = new TestGenerationDefaultsProperties();
		defaults.setQuestionCount(10);
		defaults.setQuestionGenerationBatchSize(5);
		defaults.setChunksPerQuestion(4);
		defaults.setMinChunksPerTest(20);
		defaults.setMinChunksPerQuestion(1);
		defaults.setMaxConsecutiveZeroProgressBatches(1);
		defaults.setCoverageMode(TestCoverageMode.BALANCED_PER_DOC_CHUNKS);
		defaults.setAnswerCardinality(AnswerCardinality.SINGLE_CORRECT);
		defaults.setAvoidRepeats(false);
		defaults.setPromptTemplateId("mcq-default");
		defaults.setGenerationModel("gpt-4.1");

		when(draftValidator.validateAndExpandTopicsAndDocuments(eq(List.of(TENANT)), any()))
				.thenAnswer(inv -> inv.getArgument(1));
		when(tx.persistTest(eq(TENANT), any(), any())).thenAnswer(inv -> {
			com.knowgauge.core.model.Test t = inv.getArgument(1);
			t.setId(TEST_ID);
			return t;
		});
		when(tx.finishGeneration(eq(TENANT), eq(TEST_ID), anyList(), anyList()))
				.thenReturn(QuestionFixtures.test(AnswerCardinality.SINGLE_CORRECT, TestStatus.GENERATED));

		service = new TestGenerationServiceImpl(retrievingService, batchGenerator, draftValidator, tx,
				mock(TestRepository.class), questionRepository, chunkRepository, ctx, defaults,
				new TestQuestionValidator(), ContentScopes.ownTenantOnly(ctx), mock(UsageService.class),
				new GenerationSlots(TenantSettings.noLimits()), tenantSettings, com.knowgauge.core.support.Permissions.unrestricted());
	}

	private static com.knowgauge.core.model.Test draft(int questionCount) {
		return com.knowgauge.core.model.Test.builder().documentIds(List.of(3L, 4L)).questionCount(questionCount)
				.build();
	}

	/** Retrieval returns chunk ids 101..(100+count); the repository loads them in reverse order. */
	private List<Long> givenChunks(int count) {
		List<Long> ids = LongStream.rangeClosed(101, 100 + count).boxed().toList();
		List<ChunkEmbedding> embeddings = new ArrayList<>();
		List<DocumentChunk> loaded = new ArrayList<>();
		for (Long id : ids) {
			embeddings.add(ChunkEmbedding.builder().chunkId(id).documentId(3L).build());
			loaded.add(DocumentChunk.builder().id(id).chunkText("chunk " + id).build());
		}
		when(retrievingService.retrieveTop(eq(List.of(TENANT)), anyList(), anyInt(), any(), any(), anyMap(), anyInt()))
				.thenReturn(embeddings);
		java.util.Collections.reverse(loaded);
		when(chunkRepository.findByTenantIdInAndIdIn(eq(List.of(TENANT)), anyList())).thenReturn(loaded);
		return ids;
	}

	/** Each batch returns {@code size} questions whose texts come from {@code text(batchIndex, i)}. */
	private void givenBatches(Function<int[], String> text) {
		when(batchGenerator.generateBatch(any())).thenAnswer(inv -> {
			BatchRequest req = inv.getArgument(0);
			List<TestQuestion> out = new ArrayList<>();
			for (int i = 0; i < req.batchSize(); i++) {
				String q = text.apply(new int[] { req.batchIndex(), i });
				TestQuestion question = QuestionFixtures.draft(QuestionFixtures.version(q, Set.of(OptionLetter.A),
						q + " a", q + " b", q + " c", q + " d"));
				question.setQuestionIndex(req.startIndex() + i);
				out.add(question);
			}
			return out;
		});
	}

	@Test
	void theDefaultsOfANewTestAreTheWorkspacesOwnValuesElseTheSystemValues() {
		assertThat(service.defaults().getQuestionCount()).isEqualTo(10);

		when(tenantSettings.ownValues(TENANT)).thenReturn(Map.of(ConfigKeys.QUESTION_COUNT, "5"));

		assertThat(service.defaults().getQuestionCount()).isEqualTo(5);
		assertThat(service.defaults().getCoverageMode()).isEqualTo(TestCoverageMode.BALANCED_PER_DOC_CHUNKS);
	}

	@Test
	void eachBatchGetsItsOwnChunkSliceAndTheQuestionsToAvoid() {
		List<Long> ids = givenChunks(15);
		givenBatches(bi -> "Question " + bi[0] + "." + bi[1]);

		service.generate(draft(10));

		ArgumentCaptor<BatchRequest> req = ArgumentCaptor.forClass(BatchRequest.class);
		verify(batchGenerator, times(2)).generateBatch(req.capture());
		BatchRequest first = req.getAllValues().get(0);
		BatchRequest second = req.getAllValues().get(1);

		assertThat(first.chunkIds()).hasSize(7).doesNotContainAnyElementsOf(second.chunkIds());
		List<Long> union = new ArrayList<>(first.chunkIds());
		union.addAll(second.chunkIds());
		assertThat(union).isEqualTo(ids);
		assertThat(first.chunks()).extracting(DocumentChunk::getId).isEqualTo(first.chunkIds());
		assertThat(second.chunks()).extracting(DocumentChunk::getId).isEqualTo(second.chunkIds());

		assertThat(first.avoidQuestionTexts()).isEmpty();
		assertThat(second.avoidQuestionTexts()).containsExactly("Question 1.0", "Question 1.1", "Question 1.2",
				"Question 1.3", "Question 1.4");
	}

	@Test
	void eachBatchAlsoAvoidsTheEarlierQuestionsOfItsReusedChunks() {
		givenChunks(15); // batch 1 gets the chunks 101 to 107, batch 2 the others
		givenBatches(bi -> "Question " + bi[0] + "." + bi[1]);
		Map<Long, List<String>> used = Map.of(101L, List.of("Earlier 1", "Earlier 2"), 102L, List.of("Earlier 2"), 115L,
				List.of("Earlier 3"));
		when(questionRepository.findQuestionTextsByUsedChunk(TENANT, List.of(3L, 4L))).thenReturn(used);
		com.knowgauge.core.model.Test test = draft(10);
		test.setAvoidRepeats(true);

		service.generate(test);

		verify(retrievingService).retrieveTop(List.of(TENANT), List.of(3L, 4L), 40,
				TestCoverageMode.BALANCED_PER_DOC_CHUNKS, null, used, 10);
		ArgumentCaptor<BatchRequest> req = ArgumentCaptor.forClass(BatchRequest.class);
		verify(batchGenerator, times(2)).generateBatch(req.capture());
		assertThat(req.getAllValues().get(0).avoidQuestionTexts()).containsExactly("Earlier 1", "Earlier 2");
		assertThat(req.getAllValues().get(1).avoidQuestionTexts()).hasSize(6).endsWith("Earlier 3");
	}

	@Test
	void withoutAvoidRepeatsUsedChunksAreNotLookedUp() {
		givenChunks(15);
		givenBatches(bi -> "Question " + bi[0] + "." + bi[1]);

		service.generate(draft(10));

		verify(questionRepository, never()).findQuestionTextsByUsedChunk(any(), any());
		verify(retrievingService).retrieveTop(List.of(TENANT), List.of(3L, 4L), 40,
				TestCoverageMode.BALANCED_PER_DOC_CHUNKS, null, Map.of(), 10);
	}

	@Test
	void duplicatesOfEarlierQuestionsAreDroppedAndIndexesStaySequential() {
		givenChunks(15);
		// Batch 2 repeats batch 1's first question; the shortfall is filled by batch 3
		givenBatches(bi -> bi[0] == 2 && bi[1] == 0 ? "Question 1.0" : "Question " + bi[0] + "." + bi[1]);

		service.generate(draft(10));

		ArgumentCaptor<List<TestQuestion>> saved = ArgumentCaptor.captor();
		verify(tx).finishGeneration(eq(TENANT), eq(TEST_ID), saved.capture(), anyList());
		List<TestQuestion> questions = saved.getValue();
		assertThat(questions).extracting(TestQuestion::getQuestionIndex).containsExactly(0, 1, 2, 3, 4, 5, 6, 7, 8,
				9);
		assertThat(new HashSet<>(questions.stream().map(TestQuestion::getQuestionText).toList())).hasSize(10);
		verify(batchGenerator, times(3)).generateBatch(any());
	}

	@Test
	void withoutOwnValuesTheSystemValuesFillInTheRequest() {
		givenChunks(15);
		givenBatches(bi -> "Question " + bi[0] + "." + bi[1]);

		service.generate(com.knowgauge.core.model.Test.builder().documentIds(List.of(3L, 4L)).build());

		ArgumentCaptor<com.knowgauge.core.model.Test> persisted = ArgumentCaptor.captor();
		verify(tx).persistTest(eq(TENANT), persisted.capture(), any());
		assertThat(persisted.getValue().getQuestionCount()).isEqualTo(10);
		assertThat(persisted.getValue().getGenerationModel()).isEqualTo("gpt-4.1");
		assertThat(persisted.getValue().getGenerationParams()).isNull();
		// Batches of 5, the system value
		verify(batchGenerator, times(2)).generateBatch(any());
	}

	@Test
	void theTenantsOwnConfigurationWinsOverTheSystemValues() {
		when(tenantSettings.ownValues(TENANT)).thenReturn(Map.of(ConfigKeys.QUESTION_COUNT, "6",
				ConfigKeys.DIFFICULTY, "HARD", ConfigKeys.GENERATION_MODEL, "gpt-own",
				ConfigKeys.VERIFICATION_MODEL, "gpt-check-own", ConfigKeys.QUESTIONS_PER_CALL, "3"));
		givenChunks(15);
		givenBatches(bi -> "Question " + bi[0] + "." + bi[1]);

		service.generate(com.knowgauge.core.model.Test.builder().documentIds(List.of(3L, 4L)).build());

		ArgumentCaptor<com.knowgauge.core.model.Test> persisted = ArgumentCaptor.captor();
		verify(tx).persistTest(eq(TENANT), persisted.capture(), any());
		com.knowgauge.core.model.Test test = persisted.getValue();
		assertThat(test.getQuestionCount()).isEqualTo(6);
		assertThat(test.getDifficulty()).isEqualTo(TestDifficulty.HARD);
		assertThat(test.getGenerationModel()).isEqualTo("gpt-own");
		// The answer checking model travels with the test to the testgeneration module.
		assertThat(test.getGenerationParams()).containsEntry("verificationModel", "gpt-check-own");
		// 6 questions in batches of 3, the workspace's own value
		verify(batchGenerator, times(2)).generateBatch(any());
	}

	@Test
	void aRequestsOwnChoicesWinOverTheTenantValues() {
		when(tenantSettings.ownValues(TENANT)).thenReturn(Map.of(ConfigKeys.QUESTION_COUNT, "6",
				ConfigKeys.DIFFICULTY, "HARD"));
		givenChunks(15);
		givenBatches(bi -> "Question " + bi[0] + "." + bi[1]);
		com.knowgauge.core.model.Test request = draft(10);
		request.setDifficulty(TestDifficulty.EASY);

		service.generate(request);

		ArgumentCaptor<com.knowgauge.core.model.Test> persisted = ArgumentCaptor.captor();
		verify(tx).persistTest(eq(TENANT), persisted.capture(), any());
		assertThat(persisted.getValue().getQuestionCount()).isEqualTo(10);
		assertThat(persisted.getValue().getDifficulty()).isEqualTo(TestDifficulty.EASY);
	}

	@Test
	void fewerChunksThanQuestionsFailsBeforeAnyLlmCall() {
		givenChunks(5);

		assertThatThrownBy(() -> service.generate(draft(10))).isInstanceOf(InsufficientContextException.class)
				.hasMessageContaining("5 chunks").hasMessageContaining("at least 10");

		verify(tx).markTestFailed(eq(TENANT), eq(TEST_ID), anyString());
		verify(batchGenerator, never()).generateBatch(any());
		verify(tx, never()).setUsedChunks(anyLong(), anyLong(), any(), anyList());
	}

	@Test
	void noChunksIsInsufficientContext() {
		givenChunks(0);

		assertThatThrownBy(() -> service.generate(draft(10))).isInstanceOf(InsufficientContextException.class)
				.hasMessageContaining("0 chunks");
		verify(batchGenerator, never()).generateBatch(any());
	}

	@Test
	void slicesNeverOutnumberChunks() {
		List<ChunksContext> slices = TestGenerationServiceImpl.sliceChunks(chunks(2), 20, 5);

		assertThat(slices).extracting(ChunksContext::chunkIds).containsExactly(List.of(1L), List.of(2L));
	}

	@Test
	void slicesFollowTheQuestionCountOfEachBatch() {
		// 7 questions in batches of 5 and 2: the first batch gets 5/7 of the chunks
		List<ChunksContext> slices = TestGenerationServiceImpl.sliceChunks(chunks(10), 7, 5);

		assertThat(slices).extracting(s -> s.chunkIds().size()).containsExactly(7, 3);
	}

	@Test
	void focusedTestsNeedOnlyHalfAChunkPerQuestion() {
		givenChunks(5);
		givenBatches(bi -> "Question " + bi[0] + "." + bi[1]);
		com.knowgauge.core.model.Test focused = draft(10);
		focused.setCoverageMode(TestCoverageMode.FOCUSED);
		focused.setFocusQuery("fire evacuation");

		service.generate(focused);

		verify(batchGenerator, times(2)).generateBatch(any());
	}

	@Test
	void focusedTestsWithTooFewMatchingChunksSayHowManyQuestionsFit() {
		givenChunks(4);
		com.knowgauge.core.model.Test focused = draft(10);
		focused.setCoverageMode(TestCoverageMode.FOCUSED);
		focused.setFocusQuery("fire evacuation");

		assertThatThrownBy(() -> service.generate(focused)).isInstanceOf(InsufficientContextException.class)
				.hasMessageContaining("Only 4 passages").hasMessageContaining("at most 8 questions");
		verify(batchGenerator, never()).generateBatch(any());
	}

	private static ChunksContext chunks(int count) {
		List<Long> ids = LongStream.rangeClosed(1, count).boxed().toList();
		List<DocumentChunk> chunks = new ArrayList<>();
		for (Long id : ids) {
			chunks.add(DocumentChunk.builder().id(id).build());
		}
		return new ChunksContext(chunks, ids);
	}
}
