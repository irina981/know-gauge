package com.knowgauge.core.service.recovery;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.OpenWork;
import com.knowgauge.core.model.Test;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.port.repository.DocumentRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.service.history.TestHistoryRecorder;

/** Short transactions of {@link StuckStateRecoveryJob}. */
@Service
public class StuckStateRecoveryTransactionalServiceImpl {

	static final String TEST_MESSAGE = "The generation was interrupted, for example by an update."
			+ " Please generate the test again.";
	static final String DOCUMENT_MESSAGE = "Processing was interrupted, for example by an update."
			+ " Please process the document again.";

	private final TestRepository testRepository;
	private final DocumentRepository documentRepository;
	private final TestHistoryRecorder history;

	public StuckStateRecoveryTransactionalServiceImpl(TestRepository testRepository,
			DocumentRepository documentRepository, TestHistoryRecorder history) {
		this.testRepository = testRepository;
		this.documentRepository = documentRepository;
		this.history = history;
	}

	@Transactional(readOnly = true)
	public List<OpenWork> findStuckTests(Instant before) {
		return testRepository.findCreatedSinceBefore(before);
	}

	@Transactional(readOnly = true)
	public List<OpenWork> findStuckDocuments(Instant before) {
		return documentRepository.findIngestingSinceBefore(before);
	}

	/** @return whether the test was still being generated and is FAILED now */
	@Transactional
	public boolean failTest(OpenWork work, Instant before) {
		// Locked, so a generation finishing right now is either done before or finds the test FAILED.
		Optional<Test> test = testRepository.findByTenantIdAndIdForUpdate(work.tenantId(), work.id());
		if (test.isEmpty() || test.get().getStatus() != TestStatus.CREATED) {
			return false;
		}
		Instant startedAt = test.get().getGenerationStartedAt();
		if (startedAt != null && !startedAt.isBefore(before)) {
			return false;
		}
		if (testRepository.markFailed(work.tenantId(), work.id(), TEST_MESSAGE, Instant.now()) == 0) {
			return false;
		}
		history.statusChanged(work.tenantId(), work.id(), TestStatus.FAILED, null, Map.of("error", TEST_MESSAGE));
		return true;
	}

	/** @return whether the document was still being ingested and is FAILED now */
	@Transactional
	public boolean failDocument(OpenWork work, Instant before) {
		return documentRepository.markFailedIfStartedBefore(work.tenantId(), work.id(), before, DOCUMENT_MESSAGE) > 0;
	}
}
