package com.knowgauge.core.service.testgeneration.validation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.knowgauge.core.exception.ResourceNotFoundException;
import com.knowgauge.core.model.Document;
import com.knowgauge.core.model.Test;
import com.knowgauge.core.model.Topic;
import com.knowgauge.core.model.enums.DocumentStatus;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.service.content.DocumentService;
import com.knowgauge.core.service.content.TopicService;

/**
 * Validates Test draft BEFORE generation begins.
 *
 * Responsibilities:
 * - Validate test draft structure (name, description, sources + questionCount)
 * - Ensure topics/documents exist and belong to tenant
 * - Resolve all source documents: explicit documentIds (which must be INGESTED) plus the INGESTED documents of
 *   the selected topics and all their sub-topics (others are skipped)
 * - Fail when no ingested source document remains
 *
 * Returns the resolved documentIds that should be considered as generation sources.
 *
 * Thread-safe and stateless.
 */
@Component
public class TestDraftValidator {

    static final int MAX_NAME_LENGTH = TestDetailsRules.MAX_NAME_LENGTH;
    static final int MAX_DESCRIPTION_LENGTH = TestDetailsRules.MAX_DESCRIPTION_LENGTH;
    static final int MAX_FOCUS_QUERY_LENGTH = 2000;

    private final DocumentService documentService;
    private final TopicService topicService;

    public TestDraftValidator(DocumentService documentService, TopicService topicService) {
        this.documentService = documentService;
        this.topicService = topicService;
    }

    /**
     * @param sourceTenantIds tenants whose topics and documents may be used: the own tenant and the library
     */
    public Test validateAndExpandTopicsAndDocuments(Collection<Long> sourceTenantIds, Test testDraft) {

        validateTestNotNull(testDraft);

        
        List<Long> topicIds = safeList(testDraft.getTopicIds());
        List<Long> explicitDocumentIds = safeList(testDraft.getDocumentIds());

        normalizeAndValidateNameAndDescription(testDraft);
        normalizeAndValidateFocusQuery(testDraft);
        validateAtLeastOneSourceSelected(topicIds, explicitDocumentIds);
        validateQuestionCount(testDraft);

        validateTopicsExistAndBelongToTenant(sourceTenantIds, topicIds);

        // Explicitly chosen documents must be ingested: the user asked for exactly these.
        List<Document> explicitDocuments = validateDocumentsExistAndBelongToTenant(sourceTenantIds, explicitDocumentIds);
        validateAllDocumentsIngested(explicitDocuments);

        // A topic stands for its whole subtree, so a parent topic without documents of its own works too. Documents
        // under it that are not ingested (yet) are skipped instead of failing the whole test.
        List<Long> expandedTopicIds = expandTopicIdsWithDescendants(sourceTenantIds, topicIds);
        List<Document> topicDocuments = resolveIngestedDocumentsFromTopics(sourceTenantIds, expandedTopicIds);

        List<Document> allSourceDocuments = mergeDocuments(explicitDocuments, topicDocuments);

        validateNonEmptySources(allSourceDocuments);
        testDraft.setDocumentIds(allSourceDocuments.stream().map(doc -> doc.getId()).toList());
        testDraft.setTopicIds(expandedTopicIds);

        return testDraft;
    }
    
    // ---------------------------
    // Expand topic IDs with all the descendants' IDs
    // ---------------------------
    
    private List<Long> expandTopicIdsWithDescendants(Collection<Long> sourceTenantIds, List<Long> topicIds) {

        if (topicIds == null || topicIds.isEmpty()) return List.of();

        Set<Long> expanded = new LinkedHashSet<>();

        topicIds.stream()
            .filter(Objects::nonNull)
            .forEach(rootId -> {

                expanded.add(rootId);

                topicService.getDescendants(rootId).stream()
                    .filter(t -> sourceTenantIds.contains(t.getTenantId()))
                    .map(Topic::getId)
                    .forEach(expanded::add);
            });

        return List.copyOf(expanded);
    }


    // ---------------------------
    // Individual validation steps
    // ---------------------------

    private void validateTestNotNull(Test test) {
        if (test == null) {
            throw new IllegalArgumentException("Test must not be null");
        }
    }

    /**
     * Trims name and description. The name is required (clients supply the
     * default); a blank description is stored as null.
     */
    private void normalizeAndValidateNameAndDescription(Test test) {
        test.setName(TestDetailsRules.normalizeName(test.getName()));
        test.setDescription(TestDetailsRules.normalizeDescription(test.getDescription()));
    }

    /**
     * FOCUSED coverage needs the text to search for; the other modes ignore it,
     * so it is dropped for them.
     */
    private void normalizeAndValidateFocusQuery(Test test) {
        if (test.getCoverageMode() != TestCoverageMode.FOCUSED) {
            test.setFocusQuery(null);
            return;
        }
        String focus = test.getFocusQuery() == null ? "" : test.getFocusQuery().strip();
        if (focus.isEmpty()) {
            throw new IllegalArgumentException(
                    "Test.focusQuery is required for FOCUSED coverage: describe what the questions should be about.");
        }
        if (focus.length() > MAX_FOCUS_QUERY_LENGTH) {
            throw new IllegalArgumentException(
                    "Test.focusQuery must be at most " + MAX_FOCUS_QUERY_LENGTH + " characters.");
        }
        test.setFocusQuery(focus);
    }

    private void validateAtLeastOneSourceSelected(List<Long> topicIds, List<Long> documentIds) {
        if (topicIds.isEmpty() && documentIds.isEmpty()) {
            throw new IllegalArgumentException("Test must specify at least one topicId or documentId.");
        }
    }

    private void validateQuestionCount(Test test) {
        if (test.getQuestionCount() == null || test.getQuestionCount() <= 0) {
            throw new IllegalArgumentException("Test.questionCount must be > 0");
        }
    }

    private List<Topic> validateTopicsExistAndBelongToTenant(Collection<Long> sourceTenantIds, List<Long> topicIds) {

        List<Topic> topics = new ArrayList<>();

        for (Long topicId : topicIds) {

            Topic topic = topicService.get(topicId)
                    .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + topicId));

            validateBelongsToTenant("Topic", topicId, sourceTenantIds, topic.getTenantId());

            topics.add(topic);
        }

        return topics;
    }

    private List<Document> validateDocumentsExistAndBelongToTenant(Collection<Long> sourceTenantIds, List<Long> documentIds) {

        List<Document> documents = new ArrayList<>();

        for (Long documentId : documentIds) {

            Document document = documentService.get(documentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Document not found: " + documentId));

            validateBelongsToTenant("Document", documentId, sourceTenantIds, document.getTenantId());

            documents.add(document);
        }

        return documents;
    }

    /** Ingested documents of the given topics (the selected topics plus all their descendants). */
    private List<Document> resolveIngestedDocumentsFromTopics(Collection<Long> sourceTenantIds, List<Long> topicIds) {

        if (topicIds.isEmpty()) {
            return List.of();
        }

        List<Document> docs = documentService.findByTopicIds(sourceTenantIds, topicIds);

        for (Document d : docs) {
            validateBelongsToTenant("Document", d.getId(), sourceTenantIds, d.getTenantId());
        }

        return docs.stream().filter(d -> d.getStatus() == DocumentStatus.INGESTED).toList();
    }

    private void validateNonEmptySources(List<Document> sourceDocuments) {
        if (sourceDocuments.isEmpty()) {
            throw new IllegalArgumentException(
                    "The selected topics and their sub-topics have no ingested documents. Ingest documents first.");
        }
    }

    private void validateAllDocumentsIngested(List<Document> sourceDocuments) {
        for (Document document : sourceDocuments) {
            if (document.getStatus() != DocumentStatus.INGESTED) {
                throw new IllegalArgumentException(
                        "Document " + document.getId() + " is not INGESTED (status=" + document.getStatus() + ")");
            }
        }
    }

    private void validateBelongsToTenant(String entity, Long entityId, Collection<Long> sourceTenantIds, Long actualTenantId) {
        if (!sourceTenantIds.contains(actualTenantId)) {
            // Looks like an unknown id: the caller must not learn that it exists in another tenant.
            throw new ResourceNotFoundException(entity + " not found: " + entityId);
        }
    }

    // ---------------------------
    // Helpers
    // ---------------------------

    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }

    private List<Document> mergeDocuments(List<Document> a, List<Document> b) {

        Set<Long> seen = new LinkedHashSet<>();
        List<Document> result = new ArrayList<>();

        for (Document d : a) {
            if (d != null && d.getId() != null && seen.add(d.getId())) {
                result.add(d);
            }
        }

        for (Document d : b) {
            if (d != null && d.getId() != null && seen.add(d.getId())) {
                result.add(d);
            }
        }

        return result;
    }
}
