package com.knowgauge.restapi.mapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.knowgauge.contract.dto.QuestionSourceDto;
import com.knowgauge.contract.dto.TestQuestionDto;
import com.knowgauge.contract.dto.TestQuestionOptionDto;
import com.knowgauge.contract.dto.TestQuestionVersionDto;
import com.knowgauge.core.model.QuestionSource;
import com.knowgauge.core.model.TestQuestion;
import com.knowgauge.core.model.TestQuestionOption;
import com.knowgauge.core.model.TestQuestionVersion;
import com.knowgauge.core.model.enums.OptionLetter;
import com.knowgauge.core.service.review.QuestionSourceService;

/**
 * Maps question slots and versions to API DTOs. Map several together: their sources are then looked up at once.
 */
@Component
public class TestQuestionMapper {

	private final QuestionSourceService sourceService;

	public TestQuestionMapper(QuestionSourceService sourceService) {
		this.sourceService = sourceService;
	}

	public TestQuestionDto toDto(TestQuestion question) {
		return question == null ? null : toQuestionDtos(List.of(question)).get(0);
	}

	public List<TestQuestionDto> toQuestionDtos(List<TestQuestion> questions) {
		Map<Long, List<QuestionSource>> sources = sourceService.sourcesOf(
				questions.stream().map(TestQuestion::getCurrentVersion).filter(Objects::nonNull).toList());
		return questions.stream().map(question -> toDto(question, sources)).toList();
	}

	public List<TestQuestionVersionDto> toVersionDtos(List<TestQuestionVersion> versions) {
		Map<Long, List<QuestionSource>> sources = sourceService.sourcesOf(versions);
		return versions.stream().map(version -> toDto(version, sources)).toList();
	}

	private TestQuestionDto toDto(TestQuestion question, Map<Long, List<QuestionSource>> sources) {
		TestQuestionVersion v = question.getCurrentVersion();
		return new TestQuestionDto(question.getId(), question.getTestId(), question.getQuestionIndex(),
				question.getStatus() != null ? question.getStatus().name() : null, question.getCurrentVersionId(),
				v != null ? v.getVersionNo() : null, v != null && v.getOrigin() != null ? v.getOrigin().name() : null,
				question.getQuestionText(), mapOptions(question.getOptions()), names(question.getCorrectOptions()),
				names(question.getFlaggedOptions()), question.getExplanation(), question.getSourceChunkIds(),
				v != null ? mapSources(sources.get(v.getId())) : List.of());
	}

	private TestQuestionVersionDto toDto(TestQuestionVersion v, Map<Long, List<QuestionSource>> sources) {
		return new TestQuestionVersionDto(v.getId(), v.getQuestionId(), v.getVersionNo(),
				v.getOrigin() != null ? v.getOrigin().name() : null, v.getParentVersionId(), v.getGenerationRunId(),
				v.getVerificationRunId(), v.getQuestionText(), mapOptions(v.getOptions()), names(v.getCorrectOptions()),
				names(v.getFlaggedOptions()), v.getExplanation(), v.getSourceChunkIds(),
				mapSources(sources.get(v.getId())), v.getCreatedAt(), v.getCreatedBy());
	}

	private static List<QuestionSourceDto> mapSources(List<QuestionSource> sources) {
		return sources.stream().map(s -> new QuestionSourceDto(s.chunkId(), s.documentId(), s.documentTitle(),
				s.startPage(), s.endPage())).toList();
	}

	private Map<String, TestQuestionOptionDto> mapOptions(Map<OptionLetter, TestQuestionOption> options) {
		Map<String, TestQuestionOptionDto> result = new LinkedHashMap<>();
		if (options == null) {
			return result;
		}
		for (OptionLetter letter : OptionLetter.values()) {
			TestQuestionOption o = options.get(letter);
			if (o != null) {
				result.put(letter.name(), new TestQuestionOptionDto(letter.name(), o.getText(), o.isCorrect(),
						o.isFlagged(), o.getSuggestedText(), o.getFlagReason()));
			}
		}
		return result;
	}

	private List<String> names(List<OptionLetter> letters) {
		return letters == null ? List.of() : letters.stream().map(Enum::name).toList();
	}
}
