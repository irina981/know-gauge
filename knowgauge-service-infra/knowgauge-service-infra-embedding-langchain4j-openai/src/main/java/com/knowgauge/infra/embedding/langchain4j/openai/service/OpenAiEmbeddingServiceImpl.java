package com.knowgauge.infra.embedding.langchain4j.openai.service;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.knowgauge.core.exception.EmbeddingAuthException;
import com.knowgauge.core.exception.EmbeddingBadRequestException;
import com.knowgauge.core.exception.EmbeddingRateLimitedException;
import com.knowgauge.core.exception.EmbeddingUnavailableException;
import com.knowgauge.core.exception.EmbeddingUnexpectedException;
import com.knowgauge.core.port.embedding.EmbeddingService;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.exception.AuthenticationException;
import dev.langchain4j.exception.HttpException;
import dev.langchain4j.exception.InternalServerException;
import dev.langchain4j.exception.InvalidRequestException;
import dev.langchain4j.exception.ModelNotFoundException;
import dev.langchain4j.exception.RateLimitException;
import dev.langchain4j.exception.TimeoutException;
import dev.langchain4j.exception.UnresolvedModelServerException;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.output.TokenUsage;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

@Service
public class OpenAiEmbeddingServiceImpl implements EmbeddingService {

	private final EmbeddingModel model;
	private final String modelName;
	private final int expectedDimension;

	public OpenAiEmbeddingServiceImpl(@Qualifier("openAiEmbeddingModel") EmbeddingModel model,
			@Value("${kg.embedding.openai.model:text-embedding-3-small}") String modelName,
			@Value("${kg.embedding.dimension}") int expectedDimension) {
		this.model = model;
		this.modelName = modelName;
		this.expectedDimension = expectedDimension;
	}

	@Override
	@Retry(name = "openaiEmbedding")
	@Bulkhead(name = "openaiEmbedding", type = Bulkhead.Type.SEMAPHORE)
	@CircuitBreaker(name = "openaiEmbedding", fallbackMethod = "embedFallback")
	public Embedded embed(String text) {
		String safe = normalize(text);

		try {
			Response<Embedding> response = model.embed(safe);
			float[] vector = response.content().vector();

			if (vector == null || vector.length == 0) {
				throw new EmbeddingUnexpectedException("Provider returned empty embedding vector", null);
			}
			validate(vector);
			return new Embedded(List.of(vector), tokens(response));

		} catch (Exception e) {
			throw translateEmbeddingException(e);
		}
	}

	@Override
	@Retry(name = "openaiEmbeddingBatch")
	@Bulkhead(name = "openaiEmbeddingBatch", type = Bulkhead.Type.SEMAPHORE)
	@CircuitBreaker(name = "openaiEmbeddingBatch", fallbackMethod = "embedBatchFallback")
	public Embedded embed(List<String> texts) {
		if (texts == null || texts.isEmpty())
			return new Embedded(List.of(), 0);

		List<TextSegment> segments = texts.stream().map(this::normalize).map(TextSegment::from).toList();

		try {
			Response<List<Embedding>> response = model.embedAll(segments);
			List<Embedding> embeddings = response.content();
			if (embeddings == null || embeddings.size() != segments.size()) {
				throw new EmbeddingUnexpectedException("Unexpected embedding response size", null);
			}

			List<float[]> vectors = embeddings.stream().map(Embedding::vector).toList();
			vectors.forEach(this::validate);
			return new Embedded(vectors, tokens(response));

		} catch (Exception e) {
			throw translateEmbeddingException(e);
		}
	}

	@Override
	public String modelName() {
		return modelName;
	}

	private static int tokens(Response<?> response) {
		TokenUsage usage = response.tokenUsage();
		return usage == null || usage.inputTokenCount() == null ? 0 : usage.inputTokenCount();
	}

	private String normalize(String text) {
		String t = Objects.requireNonNull(text, "Text must not be null").trim();
		if (t.isEmpty()) {
			throw new IllegalArgumentException("Text must not be blank");
		}
		return t;
	}

	private void validate(float[] vector) {
		if (vector == null) {
			throw new IllegalStateException("Embedding vector is null");
		}
		if (vector.length != expectedDimension) {
			throw new IllegalStateException("Embedding dimension mismatch. Expected " + expectedDimension + " but got "
					+ vector.length + " for model " + modelName);
		}
	}

	private Embedded embedFallback(String text, Throwable t) {
		throw new IllegalStateException("Embedding failed (fallback). " + t.getMessage(), t);
	}

	private Embedded embedBatchFallback(List<String> texts, Throwable t) {
		throw new IllegalStateException("Batch embedding failed (fallback). " + t.getMessage(), t);
	}

	private RuntimeException translateEmbeddingException(Exception e) {

		// Our own checks (empty vector, dimension mismatch) already carry a clear message.
		if (e instanceof EmbeddingUnexpectedException || e instanceof IllegalStateException) {
			return (RuntimeException) e;
		}

		// LangChain4j wraps provider HTTP errors in typed exceptions (RateLimitException, AuthenticationException,
		// ...) with the HttpException as the cause, so search the whole cause chain.
		HttpException http = findCause(e, HttpException.class);
		if (http != null) {
			return translateHttpStatus(http.statusCode(), e);
		}
		if (findCause(e, RateLimitException.class) != null) {
			return new EmbeddingRateLimitedException("Embedding rate limited: " + rootMessage(e), e);
		}
		if (findCause(e, AuthenticationException.class) != null) {
			return new EmbeddingAuthException("Embedding auth/permission error: " + rootMessage(e), e);
		}
		if (findCause(e, InvalidRequestException.class) != null || findCause(e, ModelNotFoundException.class) != null) {
			return new EmbeddingBadRequestException("Embedding request rejected: " + rootMessage(e), e);
		}
		if (findCause(e, InternalServerException.class) != null || findCause(e, TimeoutException.class) != null
				|| findCause(e, UnresolvedModelServerException.class) != null
				|| findCause(e, IOException.class) != null) {
			return new EmbeddingUnavailableException("Embedding provider unavailable: " + rootMessage(e), e);
		}

		return new EmbeddingUnexpectedException("Unexpected embedding failure: " + rootMessage(e), e);
	}

	private RuntimeException translateHttpStatus(int code, Exception e) {
		String detail = " (" + code + "): " + rootMessage(e);
		return switch (code) {
		case 400, 404, 422 -> new EmbeddingBadRequestException("Embedding request rejected" + detail, e);
		case 401, 403 -> new EmbeddingAuthException("Embedding auth/permission error" + detail, e);
		case 408 -> new EmbeddingUnavailableException("Embedding request timed out" + detail, e);
		case 429 -> new EmbeddingRateLimitedException("Embedding rate limited" + detail, e);
		default -> code >= 500 && code <= 599
				? new EmbeddingUnavailableException("Embedding provider unavailable" + detail, e)
				: new EmbeddingUnexpectedException("Embedding HTTP error" + detail, e);
		};
	}

	private static <T extends Throwable> T findCause(Throwable t, Class<T> type) {
		for (Throwable c = t; c != null; c = (c.getCause() == c) ? null : c.getCause()) {
			if (type.isInstance(c)) {
				return type.cast(c);
			}
		}
		return null;
	}

	private static String rootMessage(Throwable t) {
		Throwable root = t;
		while (root.getCause() != null && root.getCause() != root) {
			root = root.getCause();
		}
		return root.getClass().getSimpleName() + ": " + root.getMessage();
	}
}
