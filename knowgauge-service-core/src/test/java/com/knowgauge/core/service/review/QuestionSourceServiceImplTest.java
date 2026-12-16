package com.knowgauge.core.service.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.knowgauge.core.model.Document;
import com.knowgauge.core.model.DocumentChunk;
import com.knowgauge.core.model.QuestionSource;
import com.knowgauge.core.model.TestQuestionOption;
import com.knowgauge.core.model.TestQuestionVersion;
import com.knowgauge.core.model.enums.OptionLetter;
import com.knowgauge.core.port.repository.DocumentChunkRepository;
import com.knowgauge.core.port.repository.DocumentRepository;
import com.knowgauge.core.service.content.ContentScope;

class QuestionSourceServiceImplTest {

	private static final List<Long> READABLE = List.of(5L, 1L);

	private final DocumentChunkRepository chunks = mock(DocumentChunkRepository.class);
	private final DocumentRepository documents = mock(DocumentRepository.class);
	private final ContentScope scope = mock(ContentScope.class);
	private final QuestionSourceService service = new QuestionSourceServiceImpl(chunks, documents, scope);

	@Test
	void namesCitedPassagesThenThoseInAReason() {
		when(scope.readableTenantIds()).thenReturn(READABLE);
		// 1941 is a year, not a passage; 410 was deleted with its document.
		when(chunks.findByTenantIdInAndIdIn(READABLE, Set.of(410L, 411L, 427L, 1941L)))
				.thenReturn(List.of(chunk(411, 12, 1), chunk(427, 13, 2)));
		when(documents.findByTenantIdInAndIdIn(READABLE, Set.of(12L, 13L))).thenReturn(
				List.of(document(12, "Novi Sad", "ns.pdf"), document(13, " ", "kragujevac.pdf")));
		TestQuestionVersion version = version(7, List.of(411L, 410L),
				"Source 427 states: 'U parku ... 1941.' Source 411 agrees.");

		assertThat(service.sourcesOf(List.of(version)).get(7L)).containsExactly(
				new QuestionSource(411L, 12L, "Novi Sad", 1, 2), QuestionSource.unknown(410L),
				new QuestionSource(427L, 13L, "kragujevac.pdf", 2, 3));
	}

	@Test
	void aManualQuestionHasNone() {
		assertThat(service.sourcesOf(List.of(version(8, null, null))).get(8L)).isEmpty();
	}

	private static TestQuestionVersion version(long id, List<Long> cited, String reason) {
		TestQuestionVersion version = new TestQuestionVersion();
		version.setId(id);
		version.setSourceChunkIds(cited);
		version.addOption(TestQuestionOption.builder().letter(OptionLetter.A).text("a").flagReason(reason).build());
		return version;
	}

	private static DocumentChunk chunk(long id, long documentId, int page) {
		return DocumentChunk.builder().id(id).documentId(documentId).startPage(page).endPage(page + 1).build();
	}

	private static Document document(long id, String title, String fileName) {
		return Document.builder().id(id).title(title).originalFileName(fileName).build();
	}
}
