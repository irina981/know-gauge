package com.knowgauge.restapi.dev;

import java.util.List;
import java.util.Map;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import com.knowgauge.contract.api.DevFocusSuggestionsApi;

/**
 * Focus suggestions for the dev-seeded demo topics (R__dev_seed_topics.sql), shown under the Focus field of the
 * generate form. Hard-coded here because they belong to the demo content only; the endpoint exists only when the
 * dev seed is enabled, so other environments have no suggestions. Each text was checked with the embedding model to
 * select the matching sections (see demo-content/README.md).
 */
@RestController
@ConditionalOnProperty(name = "kg.dev.seed.enabled", havingValue = "true")
@Profile("local")
public class DevFocusSuggestionsController implements DevFocusSuggestionsApi {

	/** Topic id (from the dev seed) to its focus suggestions. */
	static final Map<Long, List<String>> SUGGESTIONS = Map.of(
			// Core Java: one subject per chapter
			2500L, List.of("Primitive types, operators, casting and numeric overflow",
					"Strings, StringBuilder, text blocks and regular expressions",
					"Classes, constructors, inheritance and polymorphism", "Interfaces, enums, records and sealed types",
					"Exceptions, try-with-resources and error handling", "Generics, wildcards and type erasure",
					"Collections: List, Set, Map and their implementations", "Functional programming with lambdas and streams",
					"Threads, locks, executors and CompletableFuture",
					"JVM memory, class loading and garbage collection", "Dates, times and time zones with java.time",
					"Serialization and file input and output"),
			// Corvane Systems › Employee Onboarding & Compliance
			7000L, List.of("Passwords, passphrases and multi-factor authentication",
					"Recognising and reporting phishing emails",
					"Data classification levels: public, internal, confidential and restricted",
					"Gifts, hospitality and bribery limits", "Travel bookings and expense claims",
					"Annual leave, sick leave and parental leave"),
			// Corvane Systems › Office Guides
			9000L, List.of("Fire evacuation, alarms, assembly points and fire wardens",
					"Parking, electric car charging, bicycles and public transport",
					"Kitchen, coffee, fridge rules and team lunches",
					"Booking meeting rooms and registering visitors"),
			// Generative and Responsible AI: one subject per chapter
			11500L, List.of("Fields of AI: machine learning, deep learning, computer vision and speech recognition",
					"How language models work: tokens, encoder, decoder and output",
					"Choosing, fine-tuning and distilling models", "Prompt engineering techniques",
					"Embeddings, semantic search and RAG", "AI agents, their benefits and risks",
					"Building chat and text generation applications",
					"Security threats: prompt injection, data poisoning and data leakage",
					"Transparency, accountability and human oversight", "Bias and fairness in AI systems",
					"Data protection, privacy and lawful use of AI", "AI governance and assurance",
					"Planning, staffing and buying AI projects",
					"GOV.UK Chat, NHS and other AI projects: problem, technology and results"),
			// English Grammar and Usage: one subject per chapter
			12500L, List.of("Present, past, future and perfect tenses", "Modal verbs: can, could, should, must and would",
					"Conditional sentences with if, unless and wish", "The passive voice and reported speech",
					"Gerunds, infinitives and participles", "Phrasal verbs and their meanings",
					"Count and noncount nouns, articles and quantifiers", "Pronouns and subject-verb agreement",
					"Adjectives, adverbs, comparatives and superlatives", "Prepositions of time, place and movement",
					"Relative and adverb clauses, questions and word order",
					"Commonly confused words and the difference between them",
					"Polite requests, opinions and everyday conversation"));

	@Override
	public ResponseEntity<Map<Long, List<String>>> getFocusSuggestions() {
		return ResponseEntity.ok(SUGGESTIONS);
	}
}
