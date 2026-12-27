package com.knowgauge.core.service.testgeneration.schema;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.InputStream;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

class VerificationOutputTemplateTest {

	/** The model writes its reply in this order, so it has to reason before it decides (ADR025). */
	@Test
	void theExplanationComesBeforeTheVerdict() throws Exception {
		try (InputStream template = getClass().getResourceAsStream("/prompttemplates/verification-output-template.json")) {
			JsonNode answer = new ObjectMapper().readTree(template).at("/results/0/evaluatedAnswers/0");

			assertThat(answer.fieldNames()).toIterable().containsExactly("option", "originalAnswer", "explanation",
					"verdict", "replacementAnswer");
		}
	}
}
