package com.knowgauge.core.service.testgeneration;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.knowgauge.core.exception.TestGenerationInterruptedException;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.port.repository.TestQuestionRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.service.history.TestHistoryRecorder;

/** A generation that ends after recovery failed its test changes nothing (ADR020). */
class FinishGenerationTest {

	private final TestRepository tests = mock(TestRepository.class);
	private final TestQuestionRepository questions = mock(TestQuestionRepository.class);
	private final TestHistoryRecorder history = mock(TestHistoryRecorder.class);
	private final TestGenerationTransactionalServiceImpl service = new TestGenerationTransactionalServiceImpl(tests,
			questions, history);

	@Test
	void aLateResultIsDropped() {
		when(tests.markGenerated(any(), any(), any())).thenReturn(0);

		assertThatThrownBy(() -> service.finishGeneration(1L, 2L, List.of(), List.of()))
				.isInstanceOf(TestGenerationInterruptedException.class);

		verifyNoInteractions(questions, history);
	}

	@Test
	void theStatusIsSetBeforeTheQuestionsAreSaved() {
		when(tests.markGenerated(any(), any(), any())).thenReturn(1);
		when(questions.saveNewWithInitialVersions(any())).thenReturn(List.of());
		when(tests.findByTenantIdAndId(1L, 2L)).thenReturn(Optional
				.of(com.knowgauge.core.model.Test.builder().id(2L).tenantId(1L).status(TestStatus.GENERATED).build()));

		service.finishGeneration(1L, 2L, List.of(), List.of());

		InOrder order = inOrder(tests, questions, history);
		order.verify(tests).markGenerated(any(), any(), any());
		order.verify(questions).saveNewWithInitialVersions(any());
		order.verify(history).statusChanged(1L, 2L, TestStatus.GENERATED, null, null);
	}

	@Test
	void failingATestThatIsNotCreatedAnyMoreIsNotAnError() {
		when(tests.markFailed(any(), any(), any(), any())).thenReturn(0);

		assertThatCode(() -> service.markTestFailed(1L, 2L, "late")).doesNotThrowAnyException();

		verifyNoInteractions(history);
	}
}
