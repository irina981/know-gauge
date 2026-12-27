package com.knowgauge.contract.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Generated test details returned by API")
public record TestDto(
		@Schema(description = "Test identifier", example = "5001") Long id,
		@Schema(description = "Owning tenant identifier", example = "1") Long tenantId,
		@Schema(description = "Test name", example = "Java Concurrency – Medium (10 questions)") String name,
		@Schema(description = "Optional free-text description", example = "Practice test for the threads and executors chapters") String description,
		@Schema(description = "Topics used for generation", example = "[101, 102]") List<Long> topicIds,
		@Schema(description = "Documents used for generation", example = "[2001, 2002]") List<Long> documentIds,
		@Schema(description = "Configured difficulty", example = "MEDIUM") String difficulty,
		@Schema(description = "Whether chunks that earlier tests haven't used were preferred", example = "false") boolean avoidRepeats,
		@Schema(description = "Coverage strategy", example = "BALANCED_PER_DOC_CHUNKS") String coverageMode,
		@Schema(description = "Text the chunks were matched against, for FOCUSED coverage", example = "Thread pools and how to shut down an ExecutorService") String focusQuery,
		@Schema(description = "Requested number of questions", example = "10") Integer questionCount,
		@Schema(description = "Answer cardinality mode", example = "SINGLE_CORRECT") String answerCardinality,
		@Schema(description = "Generation status", example = "COMPLETED") String status,
		@Schema(description = "Generation model used", example = "gpt-4o-mini") String generationModel,
		@Schema(description = "Prompt template id", example = "mcq-default") String promptTemplateId,
		@Schema(description = "Generation parameters used", example = "{\"temperature\":0.2,\"topP\":1.0}") Map<String, Object> generationParams,
		@Schema(description = "Generation start time (UTC)", example = "2026-02-18T10:15:30Z") Instant generationStartedAt,
		@Schema(description = "Generation finish time (UTC)", example = "2026-02-18T10:15:45Z") Instant generationFinishedAt,
		@Schema(description = "Generation failure time (UTC)", example = "2026-02-18T10:15:45Z") Instant generationFailedAt,
		@Schema(description = "Failure reason when status is FAILED", example = "Model request timed out") String generationErrorMessage,
		@Schema(description = "Token of the shared link (/t/{token}); the link works while the test is PUBLISHED", example = "dGhpcy1pcy1hLXRva2Vu") String publicToken,
		@Schema(description = "User who created the test", example = "7") Long createdBy,
		@Schema(description = "That user's name, else email; null when unknown. Kept for a user who left the workspace (createdByLeft)", example = "Ana Petrovic") String createdByName,
		@Schema(description = "True when the creator's account was deleted: they left the workspace (KG-77)", example = "false") boolean createdByLeft,
		@Schema(description = "True when the caller may not change the test: a viewer, a TENANT_USER for a test someone else created, or an ADMIN viewing another workspace (ADR013, ADR017)", example = "false") boolean readOnly) {
}
