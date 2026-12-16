package com.knowgauge.core.service.review;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.knowgauge.core.model.Document;
import com.knowgauge.core.model.DocumentChunk;
import com.knowgauge.core.model.QuestionSource;
import com.knowgauge.core.model.TestQuestionOption;
import com.knowgauge.core.model.TestQuestionVersion;
import com.knowgauge.core.port.repository.DocumentChunkRepository;
import com.knowgauge.core.port.repository.DocumentRepository;
import com.knowgauge.core.service.content.ContentScope;

@Service
public class QuestionSourceServiceImpl implements QuestionSourceService {

	/** Any number in a reason may be a passage's id. One that is not, e.g. a year, costs a lookup and is left out. */
	private static final Pattern NUMBER = Pattern.compile("\\b\\d{1,18}\\b");

	private final DocumentChunkRepository chunkRepository;
	private final DocumentRepository documentRepository;
	private final ContentScope contentScope;

	public QuestionSourceServiceImpl(DocumentChunkRepository chunkRepository, DocumentRepository documentRepository,
			ContentScope contentScope) {
		this.chunkRepository = chunkRepository;
		this.documentRepository = documentRepository;
		this.contentScope = contentScope;
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, List<QuestionSource>> sourcesOf(Collection<TestQuestionVersion> versions) {
		Set<Long> ids = new HashSet<>();
		versions.forEach(version -> {
			ids.addAll(cited(version));
			ids.addAll(named(version));
		});
		Map<Long, QuestionSource> sources = load(ids);
		Map<Long, List<QuestionSource>> byVersion = new HashMap<>();
		for (TestQuestionVersion version : versions) {
			Set<QuestionSource> found = new LinkedHashSet<>();
			cited(version).forEach(id -> found.add(sources.getOrDefault(id, QuestionSource.unknown(id))));
			named(version).stream().map(sources::get).filter(Objects::nonNull).forEach(found::add);
			byVersion.put(version.getId(), List.copyOf(found));
		}
		return byVersion;
	}

	private Map<Long, QuestionSource> load(Set<Long> chunkIds) {
		if (chunkIds.isEmpty()) {
			return Map.of();
		}
		List<Long> tenantIds = contentScope.readableTenantIds();
		List<DocumentChunk> chunks = chunkRepository.findByTenantIdInAndIdIn(tenantIds, chunkIds);
		Set<Long> documentIds = chunks.stream().map(DocumentChunk::getDocumentId).collect(Collectors.toSet());
		if (documentIds.isEmpty()) {
			return Map.of();
		}
		Map<Long, Document> documents = documentRepository.findByTenantIdInAndIdIn(tenantIds, documentIds).stream()
				.collect(Collectors.toMap(Document::getId, Function.identity()));
		return chunks.stream().filter(chunk -> documents.containsKey(chunk.getDocumentId()))
				.collect(Collectors.toMap(DocumentChunk::getId,
						chunk -> source(chunk, documents.get(chunk.getDocumentId()))));
	}

	private static QuestionSource source(DocumentChunk chunk, Document document) {
		String title = document.getTitle() == null || document.getTitle().isBlank() ? document.getOriginalFileName()
				: document.getTitle();
		return new QuestionSource(chunk.getId(), document.getId(), title, chunk.getStartPage(), chunk.getEndPage());
	}

	private static List<Long> cited(TestQuestionVersion version) {
		return version.getSourceChunkIds() == null ? List.of()
				: version.getSourceChunkIds().stream().filter(Objects::nonNull).toList();
	}

	private static List<Long> named(TestQuestionVersion version) {
		return version.getOptions().values().stream().map(TestQuestionOption::getFlagReason).filter(Objects::nonNull)
				.flatMap(reason -> NUMBER.matcher(reason).results()).map(match -> Long.valueOf(match.group())).toList();
	}
}
