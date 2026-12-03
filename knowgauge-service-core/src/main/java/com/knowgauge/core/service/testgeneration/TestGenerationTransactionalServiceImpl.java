package com.knowgauge.core.service.testgeneration;

import java.time.Instant;
import java.util.HashMap;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;

import com.knowgauge.core.exception.TestGenerationInterruptedException;
import com.knowgauge.core.model.Test;
import com.knowgauge.core.model.TestQuestion;
import com.knowgauge.core.model.TestQuestionVersion;
import com.knowgauge.core.model.enums.TestEventType;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.port.repository.TestQuestionRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.service.history.TestHistoryRecorder;

/**
 * Short transactions of the generation flow. Every state change is recorded in
 * the test history in the same transaction.
 */
@Slf4j
@Service
public class TestGenerationTransactionalServiceImpl {

	private final TestRepository testRepository;
	private final TestQuestionRepository testQuestionRepository;
	private final TestHistoryRecorder history;

	public TestGenerationTransactionalServiceImpl(TestRepository testRepository,
			TestQuestionRepository testQuestionRepository, TestHistoryRecorder history) {
		this.testRepository = testRepository;
		this.testQuestionRepository = testQuestionRepository;
		this.history = history;
	}

	@Transactional
	public Test persistTest(Long tenantId, Test toSave, Long actorUserId) {
		toSave.setTenantId(tenantId);
		toSave.setStatus(TestStatus.CREATED);
		toSave.setGenerationStartedAt(Instant.now());

		Map<String, Object> params = toSave.getGenerationParams();
		if (params == null) {
			params = new HashMap<>();
		}
		params.remove("error"); // Just in case, remove any error info from previous failed attempt.
		toSave.setGenerationParams(params);

		Test saved = testRepository.save(toSave);
		history.testEvent(tenantId, saved.getId(), TestEventType.TEST_CREATED, actorUserId, null);
		return saved;
	}

	/**
	 * Persists the generated questions and sets the test GENERATED, or REQUIRES_REVIEW when any question has flagged
	 * options, all or nothing. The status update comes first and only changes a CREATED test: it decides between this
	 * and recovery (ADR020) and locks the row. Reading the status instead could see an old one, because the request's
	 * persistence context still holds the test.
	 *
	 * @throws TestGenerationInterruptedException when the test is no longer CREATED; nothing is saved then
	 */
	@Transactional
	public Test finishGeneration(Long tenantId, Long testId, List<TestQuestion> questions,
			List<Long> defaultSourceChunkIds) {
		questions.forEach(q -> q.setStatus(q.deriveStatus()));
		int needingReview = (int) questions.stream().filter(TestQuestion::needsReview).count();
		TestStatus status = needingReview > 0 ? TestStatus.REQUIRES_REVIEW : TestStatus.GENERATED;
		Instant now = Instant.now();
		int updated = needingReview > 0 ? testRepository.markRequiresReview(tenantId, testId, now)
				: testRepository.markGenerated(tenantId, testId, now);
		if (updated == 0) {
			throw new TestGenerationInterruptedException(testId);
		}
		List<TestQuestion> saved = persistGeneratedQuestions(tenantId, testId, questions, defaultSourceChunkIds);
		history.statusChanged(tenantId, testId, status, null,
				needingReview > 0 ? Map.of("questionsNeedingReview", needingReview) : null);
		log.info("    Test generation {} - Persisted {} questions ({} need review)", testId, saved.size(), needingReview);
		return testRepository.findByTenantIdAndId(tenantId, testId).orElseThrow();
	}

	/**
	 * Persists generated drafts as question slots with version 1, and records
	 * QUESTION_GENERATED / OPTION_FLAGGED events.
	 *
	 * @param defaultSourceChunkIds sources for questions that cited none
	 */
	private List<TestQuestion> persistGeneratedQuestions(Long tenantId, Long testId, List<TestQuestion> questions,
			List<Long> defaultSourceChunkIds) {
		for (TestQuestion q : questions) {
			q.setTenantId(tenantId);
			q.setTestId(testId);

			TestQuestionVersion v = q.getCurrentVersion();
			v.setTenantId(tenantId);
			v.setVersionNo(1);
			v.setParentVersionId(null);
			v.setCreatedBy(null); // system
			v.setCreatedAt(Instant.now());
			if (v.getSourceChunkIds() == null || v.getSourceChunkIds().isEmpty()) {
				v.setSourceChunkIds(defaultSourceChunkIds);
			}
		}
		List<TestQuestion> saved = testQuestionRepository.saveNewWithInitialVersions(questions);
		history.questionsGenerated(saved);
		return saved;
	}

	@Transactional
	public void markTestFailed(Long tenantId, Long testId, String errorMessage) {
		int updated = testRepository.markFailed(tenantId, testId, errorMessage, Instant.now());
		if (updated == 0) {
			log.warn("    Test generation {} - Not marked FAILED: the test is not CREATED any more", testId);
			return;
		}
		Map<String, Object> payload = new HashMap<>();
		payload.put("error", errorMessage);
		history.statusChanged(tenantId, testId, TestStatus.FAILED, null, payload);
	}

	@Transactional
	public void setUsedChunks(Long tenantId, Long testId, Collection<Long> chunkTenantIds, List<Long> chunkIds) {
		testRepository.setUsedChunks(tenantId, testId, chunkTenantIds, chunkIds);
	}
}
