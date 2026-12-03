package com.knowgauge.core.service.testgeneration;

import java.util.List;

import org.springframework.stereotype.Component;

import com.knowgauge.core.model.GenerationRun;
import com.knowgauge.core.model.Test;
import com.knowgauge.core.model.enums.GenerationRunPurpose;
import com.knowgauge.core.model.enums.GenerationRunStatus;
import com.knowgauge.core.model.enums.TokenUsagePurpose;
import com.knowgauge.core.port.repository.GenerationRunRepository;
import com.knowgauge.core.port.testgeneration.LlmCallMetadata;
import com.knowgauge.core.service.usage.TokenUsageRecorder;

import lombok.extern.slf4j.Slf4j;

/**
 * Writes one {@link GenerationRun} per LLM call. Each save commits on its own,
 * so the record survives a later failure of the generation flow.
 */
@Slf4j
@Component
public class GenerationRunRecorder {

	private final GenerationRunRepository repository;
	private final TokenUsageRecorder tokenUsage;

	public GenerationRunRecorder(GenerationRunRepository repository, TokenUsageRecorder tokenUsage) {
		this.repository = repository;
		this.tokenUsage = tokenUsage;
	}

	/**
	 * What core knows about the call. {@code prompt} is the prompt core built; the
	 * adapter's {@link LlmCallMetadata#prompt()} (what was actually sent) wins
	 * when present.
	 */
	public record RunContext(Test test, Long questionId, GenerationRunPurpose purpose, Integer batchIndex,
			String promptTemplateId, List<Long> chunkIds, String prompt) {
	}

	public GenerationRun success(RunContext ctx, LlmCallMetadata call) {
		return save(ctx, call, GenerationRunStatus.SUCCESS, null);
	}

	public GenerationRun failure(RunContext ctx, LlmCallMetadata call, String errorMessage) {
		return save(ctx, call, GenerationRunStatus.FAILED, errorMessage);
	}

	private GenerationRun save(RunContext ctx, LlmCallMetadata call, GenerationRunStatus status, String error) {
		Test test = ctx.test();
		GenerationRun run = GenerationRun.builder().tenantId(test.getTenantId()).testId(test.getId())
				.questionId(ctx.questionId()).purpose(ctx.purpose()).batchIndex(ctx.batchIndex())
				.model(call != null && call.model() != null ? call.model() : test.getGenerationModel())
				.promptTemplateId(ctx.promptTemplateId()).retrievedChunkIds(ctx.chunkIds())
				.prompt(call != null && call.prompt() != null ? call.prompt() : ctx.prompt())
				.requestParams(call != null ? call.requestParams() : null)
				.rawResponse(call != null ? call.rawResponse() : null)
				.inputTokens(call != null ? call.inputTokens() : null)
				.outputTokens(call != null ? call.outputTokens() : null)
				.finishReason(call != null ? call.finishReason() : null).status(status).errorMessage(error).build();
		// First, so the tokens count whatever happens to the run.
		tokenUsage.record(run.getTenantId(), TokenUsagePurpose.of(run.getPurpose()), run.getModel(),
				run.getInputTokens(), run.getOutputTokens(), run.getTestId());
		GenerationRun saved = repository.save(run);
		log.debug("    Test {} - Recorded generation run {} ({}, {})", test.getId(), saved.getId(), ctx.purpose(), status);
		return saved;
	}
}
