package com.knowgauge.core.service.testgeneration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.service.access.RolePermissions;
import com.knowgauge.core.exception.InsufficientContextException;
import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.exception.TestGenerationInterruptedException;
import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.DocumentChunk;
import com.knowgauge.core.model.Test;
import com.knowgauge.core.model.TestQuestion;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.model.enums.GenerationRunPurpose;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.port.repository.DocumentChunkRepository;
import com.knowgauge.core.port.repository.TestQuestionRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.model.enums.TestDifficulty;
import com.knowgauge.core.service.content.ContentScope;
import com.knowgauge.core.service.settings.ConfigKeys;
import com.knowgauge.core.service.settings.TenantSettingsService;
import com.knowgauge.core.service.usage.UsageService;
import com.knowgauge.core.service.retrieving.RetrievingService;
import com.knowgauge.core.service.testgeneration.QuestionBatchGenerator.BatchRequest;
import com.knowgauge.core.service.testgeneration.validation.TestDraftValidator;
import com.knowgauge.core.service.testgeneration.validation.TestQuestionValidator;

import lombok.extern.slf4j.Slf4j;

/**
 * Orchestrates test generation (not transactional; see
 * {@link TestGenerationTransactionalServiceImpl}).
 *
 * <p>
 * Questions whose distractors the verifier flagged are kept with
 * {@code NEEDS_REVIEW} status, and the test ends in {@code REQUIRES_REVIEW}
 * (ADR001). Every LLM call is recorded as a generation run, every state change
 * as a test event.
 */
@Service
@Slf4j
public class TestGenerationServiceImpl implements TestGenerationService {

	static final String MDC_TEST_ID = "testId";
	/** Generation param naming the answer checking model of one test (read by the testgeneration module). */
	private static final String VERIFICATION_MODEL_PARAM = "verificationModel";

	private final RetrievingService retrievingService;
	private final QuestionBatchGenerator batchGenerator;
	private final TestDraftValidator testDraftValidator;
	private final TestGenerationTransactionalServiceImpl tx;
	private final TestRepository testRepository;
	private final TestQuestionRepository testQuestionRepository;
	private final DocumentChunkRepository documentChunkRepository;
	private final ExecutionContext executionContext;
	private final TestGenerationDefaultsProperties defaults;
	private final TestQuestionValidator questionValidator;
	private final ContentScope contentScope;
	private final UsageService usageService;
	private final GenerationSlots generationSlots;
	private final TenantSettingsService tenantSettings;

	private final RolePermissions permissions;

	public TestGenerationServiceImpl(RetrievingService retrievingService, QuestionBatchGenerator batchGenerator,
			TestDraftValidator testDraftValidator, TestGenerationTransactionalServiceImpl tx,
			TestRepository testRepository, TestQuestionRepository testQuestionRepository,
			DocumentChunkRepository documentChunkRepository, ExecutionContext executionContext,
			TestGenerationDefaultsProperties defaults, TestQuestionValidator questionValidator,
			ContentScope contentScope, UsageService usageService, GenerationSlots generationSlots,
			TenantSettingsService tenantSettings, RolePermissions permissions) {
		this.permissions = permissions;
		this.tenantSettings = tenantSettings;
		this.retrievingService = retrievingService;
		this.generationSlots = generationSlots;
		this.usageService = usageService;
		this.batchGenerator = batchGenerator;
		this.testDraftValidator = testDraftValidator;
		this.questionValidator = questionValidator;
		this.tx = tx;
		this.testRepository = testRepository;
		this.testQuestionRepository = testQuestionRepository;
		this.documentChunkRepository = documentChunkRepository;
		this.executionContext = executionContext;
		this.defaults = defaults;
		this.contentScope = contentScope;
	}

	@Override
	public Test generate(Test testDraft) {
		permissions.requireCreateTests();
		// testId is added to the log context (MDC) once the test is persisted, so structured logs can be filtered by it.
		// One of the user's generation slots (workspace limit) is held until the test is ready or failed.
		try (GenerationSlots.Slot slot = generationSlots.acquire(currentUserId(), executionContext.tenantId())) {
			return doGenerate(testDraft);
		} finally {
			MDC.remove(MDC_TEST_ID);
		}
	}

	@Override
	public Test defaults() {
		Test defaultsOnly = new Test();
		applyDefaults(defaultsOnly, tenantSettings.ownValues(executionContext.tenantId()));
		return defaultsOnly;
	}

	@Override
	public Integer maxQuestionCount() {
		return tenantSettings.limits(executionContext.tenantId()).questionsPerTest();
	}

	private void requireAllowedQuestions(Test testDraft) {
		Integer limit = maxQuestionCount();
		if (limit != null && testDraft.getQuestionCount() != null && testDraft.getQuestionCount() > limit) {
			throw new IllegalArgumentException("A test may have at most " + limit + " questions in your workspace; "
					+ testDraft.getQuestionCount() + " were asked for.");
		}
	}

	private Test doGenerate(Test testDraft) {
		// Monthly AI token allowance (system setting): refuse before anything is persisted or sent to the LLM.
		usageService.requireTokensLeft();
		Long tenantId = executionContext.tenantId();
		Long actorUserId = currentUserId();
		// The workspace's own configuration values (ADR014) win over the system values.
		Map<String, String> own = tenantSettings.ownValues(tenantId);
		applyDefaults(testDraft, own);
		requireAllowedQuestions(testDraft);
		testDraft.setTenantId(tenantId);
		// Sources may be the own tenant's content or the library's; the test itself is always in the own tenant.
		List<Long> sourceTenantIds = contentScope.readableTenantIds(tenantId);
		log.info("*** Test generation - Started for tenantId={}, topicIds={}, documentIds={}. questionCount={}",
				tenantId, testDraft.getTopicIds(), testDraft.getDocumentIds(), testDraft.getQuestionCount());

		// 0) Validate test and expand topic and document scope
		testDraft = testDraftValidator.validateAndExpandTopicsAndDocuments(sourceTenantIds, testDraft);
		List<Long> topicIds = testDraft.getTopicIds();
		List<Long> documentIds = testDraft.getDocumentIds();
		log.info("    Test generation - Expanded topic IDs: [{}], document IDs: [{}]", topicIds, documentIds);

		// 1) Persist test (CREATED) + TEST_CREATED event
		Test test = tx.persistTest(tenantId, testDraft, actorUserId);
		MDC.put(MDC_TEST_ID, String.valueOf(test.getId()));
		test.setMinMultipleCorrectQuestionsCount(batchGenerator
				.computeMinMultipleCorrectQuestionsCount(test.getQuestionCount(), test.getAnswerCardinality()));
		log.info("    Test generation {} - Test persisted", test.getId());

		try {
			// 2) Retrieve and load chunks.
			// Avoid repeats: find the chunks that questions of the tenant's earlier tests were written from, with those
			// questions. The retrieval takes unused chunks first and adds used ones only when there are too few. It needs
			// the questions only to count them (the fewer, the less used a chunk is).
			// With the option off the map is empty, so no chunk counts as used.
			Map<Long, List<String>> usedChunks = Boolean.TRUE.equals(test.getAvoidRepeats())
					? testQuestionRepository.findQuestionTextsByUsedChunk(tenantId, documentIds)
					: Map.of();
			ChunksContext ctx = retrieveAndLoadChunks(tenantId, sourceTenantIds, test, documentIds, usedChunks);

			// 3) Generate, validate and verify questions in batches
			List<TestQuestion> questions = generateAllBatches(test, ctx, own);

			// 4) Persist all questions (slots + version 1), their history and the new status at once
			Test ready = tx.finishGeneration(tenantId, test.getId(), questions, ctx.chunkIds());
			log.info("*** Test generation {} - Completed with status {}", ready.getId(), ready.getStatus());
			return ready;

		} catch (TestGenerationInterruptedException ex) {
			// Recovery (ADR020) or a delete came first: the late result is dropped.
			log.warn("    Test generation {} - Result dropped: {}", test.getId(), ex.getMessage());
			throw ex;
		} catch (InsufficientContextException ex) {
			// Bad request rather than a server error: keep the typed exception (422)
			tx.markTestFailed(tenantId, test.getId(), ex.getMessage());
			log.info("    Test generation {} - Test marked FAILED, with message: {}.", test.getId(), ex.getMessage());
			throw ex;
		} catch (Exception ex) {
			tx.markTestFailed(tenantId, test.getId(), ex.getMessage());
			log.info("    Test generation {} - Test marked FAILED, with message: {}.", test.getId(), ex.getMessage());
			throw new RuntimeException("Test generation failed for test " + test.getId(), ex);
		}
	}

	/** Chunks and their ids, both in retrieval order. */
	record ChunksContext(List<DocumentChunk> chunks, List<Long> chunkIds) {
	}

	private ChunksContext retrieveAndLoadChunks(Long tenantId, List<Long> sourceTenantIds, Test test, List<Long> documentIds,
			Map<Long, List<String>> usedChunks) {
		List<ChunkEmbedding> embeddings = retrievingService.retrieveTop(sourceTenantIds, documentIds,
				recommendedChunkLimit(test), test.getCoverageMode(), test.getFocusQuery(),
				usedChunks, requiredChunks(test));
		List<Long> chunkIds = embeddings == null ? List.of()
				: embeddings.stream().map(ChunkEmbedding::getChunkId).distinct().toList();
		log.info("    Test generation {} - Retrieved {} chunks: [{}]", test.getId(), chunkIds.size(), chunkIds);
		requireEnoughChunks(test, chunkIds.size());

		List<DocumentChunk> loaded = documentChunkRepository.findByTenantIdInAndIdIn(sourceTenantIds, chunkIds);
		if (loaded == null || loaded.isEmpty()) {
			throw new IllegalStateException("No chunks could be loaded for retrieved embeddings (tenantIds=" + sourceTenantIds
					+ ", chunkIds=" + chunkIds.size() + ").");
		}
		// Keep retrieval order (random, mixed across documents) so batch slices mix documents too
		Map<Long, DocumentChunk> byId = new HashMap<>();
		loaded.forEach(c -> byId.put(c.getId(), c));
		List<DocumentChunk> chunks = chunkIds.stream().map(byId::get).filter(Objects::nonNull).toList();
		List<Long> loadedIds = chunks.stream().map(DocumentChunk::getId).toList();
		requireEnoughChunks(test, loadedIds.size());

		tx.setUsedChunks(tenantId, test.getId(), sourceTenantIds, loadedIds);
		return new ChunksContext(chunks, loadedIds);
	}

	/**
	 * Fails when there are fewer chunks than the minimum per requested question:
	 * {@code min-chunks-per-question} for balanced tests,
	 * {@code focused-min-chunks-per-question} (default 0.5, so up to two questions
	 * per chunk) for FOCUSED tests, whose retrieval returns only chunks about the
	 * focus.
	 */
	private void requireEnoughChunks(Test test, int available) {
		int required = requiredChunks(test);
		if (available >= required) {
			return;
		}
		if (test.getCoverageMode() == TestCoverageMode.FOCUSED) {
			int maxQuestions = (int) Math.floor(available / minChunksPerQuestion(test));
			throw InsufficientContextException.forFocus(available, required, test.getQuestionCount(), maxQuestions);
		}
		throw new InsufficientContextException(available, required, test.getQuestionCount());
	}

	private int requiredChunks(Test test) {
		return Math.max(1, (int) Math.ceil(test.getQuestionCount() * minChunksPerQuestion(test)));
	}

	private double minChunksPerQuestion(Test test) {
		if (test.getCoverageMode() == TestCoverageMode.FOCUSED) {
			return defaults.getFocusedMinChunksPerQuestion() != null ? defaults.getFocusedMinChunksPerQuestion() : 0.5;
		}
		return defaults.getMinChunksPerQuestion() != null ? defaults.getMinChunksPerQuestion() : 1;
	}

	/**
	 * Generates batches until the requested count is reached, failing after too
	 * many consecutive batches without any valid question.
	 *
	 * <p>
	 * Each planned batch gets its own slice of the chunks, and every batch is told
	 * which questions the test already has. Questions that still duplicate an
	 * earlier one are dropped.
	 */
	private List<TestQuestion> generateAllBatches(Test test, ChunksContext ctx, Map<String, String> own) {
		int batchSize = own.containsKey(ConfigKeys.QUESTIONS_PER_CALL)
				? Integer.parseInt(own.get(ConfigKeys.QUESTIONS_PER_CALL))
				: defaults.getQuestionGenerationBatchSize();
		int totalQuestions = test.getQuestionCount();
		int maxZeroProgress = defaults.getMaxConsecutiveZeroProgressBatches() != null
				? defaults.getMaxConsecutiveZeroProgressBatches()
				: 3;
		List<ChunksContext> slices = sliceChunks(ctx, totalQuestions, batchSize);
		List<TestQuestion> all = new ArrayList<>();
		int batchIndex = 0;
		int zeroProgress = 0;

		while (all.size() < totalQuestions) {
			int size = Math.min(batchSize, totalQuestions - all.size());
			// Extra batches (after a short one) cycle through the slices again
			ChunksContext slice = slices.get(batchIndex % slices.size());
			// Only the questions this test already has, with or without avoid repeats. The AI is not told what earlier
			// tests asked, not even when their chunks are used again.
			List<String> avoidTexts = all.stream().map(TestQuestion::getQuestionText).toList();
			List<TestQuestion> generated = batchGenerator.generateBatch(new BatchRequest(test, slice.chunks(),
					slice.chunkIds(), size, null, all.size(), ++batchIndex, GenerationRunPurpose.TEST_GENERATION, null,
					avoidTexts));
			List<TestQuestion> batch = dropDuplicates(test, batchIndex, generated, all);

			if (batch.isEmpty()) {
				zeroProgress++;
				log.warn("    Test generation {} - Batch No. {} returned 0 valid questions ({}/{} consecutive).",
						test.getId(), batchIndex, zeroProgress, maxZeroProgress);
				if (zeroProgress >= maxZeroProgress) {
					throw new IllegalStateException("Test generation failed for test " + test.getId() + ": "
							+ zeroProgress + " consecutive batches returned 0 valid questions. Generated "
							+ all.size() + "/" + totalQuestions
							+ " questions. Check validation rules, LLM prompt, or context quality.");
				}
			} else {
				zeroProgress = 0;
			}

			all.addAll(batch);
			log.info("    Test generation {} - Batch No. {} - Progress: {}/{} questions generated", test.getId(),
					batchIndex, all.size(), totalQuestions);
		}
		return all;
	}

	/**
	 * Splits the chunks into one contiguous slice per planned batch, sized in
	 * proportion to the batch's question count: with 10 chunks and 7 questions
	 * (batches of 5 and 2), the slices hold 7 and 3 chunks. Every slice gets at
	 * least one chunk; with fewer chunks than batches there are fewer slices, and
	 * the remaining batches reuse them.
	 */
	static List<ChunksContext> sliceChunks(ChunksContext ctx, int totalQuestions, int batchSize) {
		int n = ctx.chunks().size();
		if (n == 0 || totalQuestions <= 0) {
			return List.of(ctx);
		}
		List<ChunksContext> slices = new ArrayList<>();
		int from = 0;
		int questionsPlanned = 0;
		while (questionsPlanned < totalQuestions && from < n) {
			questionsPlanned += Math.min(batchSize, totalQuestions - questionsPlanned);
			int to = questionsPlanned >= totalQuestions ? n
					: questionsPlanned * n / totalQuestions;
			to = Math.min(n, Math.max(to, from + 1));
			slices.add(new ChunksContext(ctx.chunks().subList(from, to), ctx.chunkIds().subList(from, to)));
			from = to;
		}
		return slices;
	}

	/**
	 * Drops questions that duplicate one already accepted and renumbers the rest
	 * so indexes stay sequential.
	 */
	private List<TestQuestion> dropDuplicates(Test test, int batchIndex, List<TestQuestion> batch,
			List<TestQuestion> accepted) {
		List<TestQuestion> kept = new ArrayList<>(batch.size());
		for (TestQuestion q : batch) {
			if (questionValidator.isDuplicateOfAny(q, accepted)) {
				log.warn("    Test generation {} - Batch No. {} - Dropped duplicate question: '{}'", test.getId(),
						batchIndex, q.getQuestionText());
				continue;
			}
			q.setQuestionIndex(accepted.size() + kept.size());
			kept.add(q);
		}
		return kept;
	}

	private int recommendedChunkLimit(Test test) {
		return Math.max(defaults.getMinChunksPerTest(), test.getQuestionCount() * defaults.getChunksPerQuestion());
	}

	/**
	 * Fills in what the request left open: the workspace's own value where it has one (difficulty, question count,
	 * models), else the system value.
	 */
	private void applyDefaults(Test test, Map<String, String> own) {
		if (test.getDifficulty() == null) {
			test.setDifficulty(own.containsKey(ConfigKeys.DIFFICULTY)
					? TestDifficulty.valueOf(own.get(ConfigKeys.DIFFICULTY))
					: defaults.getDifficulty());
		}
		if (test.getAvoidRepeats() == null) {
			test.setAvoidRepeats(defaults.getAvoidRepeats());
		}
		if (test.getCoverageMode() == null) {
			test.setCoverageMode(defaults.getCoverageMode());
		}
		if (test.getQuestionCount() == null) {
			test.setQuestionCount(own.containsKey(ConfigKeys.QUESTION_COUNT)
					? Integer.valueOf(own.get(ConfigKeys.QUESTION_COUNT))
					: defaults.getQuestionCount());
		}
		if (test.getAnswerCardinality() == null) {
			test.setAnswerCardinality(defaults.getAnswerCardinality());
		}
		if (test.getMinMultipleCorrectQuestionsCount() == null) {
			test.setMinMultipleCorrectQuestionsCount(batchGenerator
					.computeMinMultipleCorrectQuestionsCount(test.getQuestionCount(), test.getAnswerCardinality()));
		}
		if (test.getLanguage() == null) {
			test.setLanguage(defaults.getLanguage());
		}
		if (isBlank(test.getPromptTemplateId())) {
			test.setPromptTemplateId(defaults.getPromptTemplateId());
		}
		if (isBlank(test.getGenerationModel())) {
			test.setGenerationModel(own.getOrDefault(ConfigKeys.GENERATION_MODEL, defaults.getGenerationModel()));
		}
		// The answer checking model is chosen by the testgeneration module; a test-level choice (generation params)
		// wins there, so the workspace's own model travels with the test. Without one, the system value applies.
		if (own.containsKey(ConfigKeys.VERIFICATION_MODEL)) {
			Map<String, Object> params = test.getGenerationParams() == null ? new HashMap<>()
					: new HashMap<>(test.getGenerationParams());
			params.putIfAbsent(VERIFICATION_MODEL_PARAM, own.get(ConfigKeys.VERIFICATION_MODEL));
			test.setGenerationParams(params);
		}
	}

	private boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private Long currentUserId() {
		var userId = executionContext.userId();
		return userId.isPresent() ? userId.getAsLong() : null;
	}

	@Override
	public Optional<Test> getById(Long testId) {
		return testRepository.findByTenantIdAndId(executionContext.tenantId(), testId);
	}

	@Override
	public List<Test> getAll() {
		return testRepository.findByTenantId(executionContext.tenantId());
	}

	@Override
	public List<Test> getAllByStatus(TestStatus status) {
		return testRepository.findByTenantIdAndStatus(executionContext.tenantId(), status);
	}

	@Override
	public Optional<List<TestQuestion>> getQuestionsByTestId(Long testId) {
		Long tenantId = executionContext.tenantId();
		if (testRepository.findByTenantIdAndId(tenantId, testId).isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(testQuestionRepository.findByTenantIdAndTestId(tenantId, testId));
	}

	@Override
	public void deleteById(Long testId) {
		permissions.requireChangeTest(testId);
		long tenantId = executionContext.tenantId();
		if (testRepository.findByTenantIdAndId(tenantId, testId).isEmpty()) {
			throw new ResourceNotFoundException("Test not found: " + testId);
		}
		testRepository.deleteByTenantIdAndId(tenantId, testId);
	}
}
