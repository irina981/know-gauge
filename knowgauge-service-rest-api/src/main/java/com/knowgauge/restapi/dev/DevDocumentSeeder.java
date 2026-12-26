package com.knowgauge.restapi.dev;

import java.io.InputStream;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;

import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.Document;
import com.knowgauge.core.port.repository.DocumentRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.service.content.DocumentService;
import com.knowgauge.core.util.HashingHelper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Configuration
@ConditionalOnProperty(name = "kg.dev.seed.enabled", havingValue = "true")
@Profile("local")
public class DevDocumentSeeder {

	/** The tenant of the seeded topic tree (R__dev_seed_topics.sql). */
	private static final long DEV_TENANT_ID = 1L;

	/** The seeded organization and personal workspaces (R__dev_workspaces.sql). */
	private static final long DEV_ORGANIZATION_ID = 2L;
	private static final long DEV_PERSONAL_ID = 3L;
	private static final long DEV_SECOND_PERSONAL_ID = 4L;

	@Bean
	CommandLineRunner seedDocuments(DocumentService documentService, DocumentRepository documentRepository,
			StorageService storageService, ExecutionContext executionContext) {
		return args -> {

			try {
				storageService.ensureBucketExists();
			} catch(Exception e) {
				log.error("Ensuring bucker exists failed: {}", e.getMessage(), e);
			}

			// No request at startup: seed each tenant as the system user (also when sign-in is on).
			executionContext.runAsSystem(DEV_TENANT_ID,
					() -> seedAll(documentService, documentRepository, DEV_TENANT_ID, SEED_DOCUMENTS));
			executionContext.runAsSystem(DEV_ORGANIZATION_ID, () -> seedAll(documentService, documentRepository,
					DEV_ORGANIZATION_ID, ORGANIZATION_DOCUMENTS));
			executionContext.runAsSystem(DEV_PERSONAL_ID,
					() -> seedAll(documentService, documentRepository, DEV_PERSONAL_ID, PERSONAL_DOCUMENTS));
			executionContext.runAsSystem(DEV_SECOND_PERSONAL_ID, () -> seedAll(documentService, documentRepository,
					DEV_SECOND_PERSONAL_ID, SECOND_PERSONAL_DOCUMENTS));
		};
	}

	/**
	 * A PDF from {@code resources/devdocs/} uploaded under a topic from {@code R__dev_seed_topics.sql}. Files are named
	 * {@code "<Area> - <title>.pdf"}. The file name is the idempotency key: when renaming a seeded document, also rename
	 * it in existing databases in {@code R__dev_seed_topics.sql}.
	 */
	private record SeedDocument(long topicId, String title, String originalFileName, String resourceFileName) {

		SeedDocument(long topicId, String title, String fileName) {
			this(topicId, title, fileName, fileName);
		}
	}

	private static final List<SeedDocument> SEED_DOCUMENTS = List.of(
			// Core Java (sources in demo-content/java-guide): one long chapter per area, in chapter order
			new SeedDocument(2510L, "Data Types, Variables and Operators",
					"Core Java - 01 Data Types and Operators.pdf"),
			new SeedDocument(2510L, "Strings, Text and Regular Expressions", "Core Java - 02 Strings and Text.pdf"),
			new SeedDocument(2510L, "Classes, Objects and Inheritance",
					"Core Java - 03 Classes and Inheritance.pdf"),
			new SeedDocument(2510L, "Interfaces, Enums, Records and Sealed Types",
					"Core Java - 04 Interfaces Enums Records.pdf"),
			new SeedDocument(2510L, "Exceptions and Error Handling", "Core Java - 05 Exceptions.pdf"),
			new SeedDocument(2520L, "Generics", "Core Java - 06 Generics.pdf"),
			new SeedDocument(2520L, "Collections", "Core Java - 07 Collections.pdf"),
			new SeedDocument(2520L, "Lambdas, Streams and Optional", "Core Java - 08 Lambdas and Streams.pdf"),
			new SeedDocument(2530L, "Threads and Concurrency", "Core Java - 09 Concurrency.pdf"),
			new SeedDocument(2530L, "The JVM, Memory and Garbage Collection", "Core Java - 10 JVM and Memory.pdf"),
			new SeedDocument(2540L, "Date and Time", "Core Java - 11 Date and Time.pdf"),
			new SeedDocument(2540L, "Files, Input/Output and Serialization", "Core Java - 12 Files and IO.pdf"),

			// Employee Onboarding & Compliance (fictional company; sources in demo-content/employee-onboarding)
			new SeedDocument(7100L, "Code of Conduct", "Corvane - Code of Conduct.pdf"),
			new SeedDocument(7100L, "Gifts, Hospitality and Anti-Bribery Policy",
					"Corvane - Gifts Hospitality and Anti-Bribery Policy.pdf"),
			new SeedDocument(7200L, "Acceptable Use Policy", "Corvane - Acceptable Use Policy.pdf"),
			new SeedDocument(7200L, "Password and MFA Standard", "Corvane - Password and MFA Standard.pdf"),
			new SeedDocument(7200L, "Phishing and Social Engineering Awareness Guide",
					"Corvane - Phishing and Social Engineering Awareness Guide.pdf"),
			new SeedDocument(7200L, "Data Classification and Handling Standard",
					"Corvane - Data Classification and Handling Standard.pdf"),
			new SeedDocument(7300L, "Employee Privacy Handbook (GDPR Basics)",
					"Corvane - Employee Privacy Handbook.pdf"),
			new SeedDocument(7300L, "Personal Data Breach Response Procedure",
					"Corvane - Personal Data Breach Response Procedure.pdf"),
			new SeedDocument(7400L, "Anti-Harassment and Equal Opportunity Policy",
					"Corvane - Anti-Harassment and Equal Opportunity Policy.pdf"),
			new SeedDocument(7400L, "Speak-Up Policy", "Corvane - Speak-Up Policy.pdf"),
			new SeedDocument(7500L, "Office Safety and Fire Evacuation Procedure",
					"Corvane - Office Safety and Fire Evacuation Procedure.pdf"),
			new SeedDocument(7500L, "Ergonomics and Home Workstation Guide",
					"Corvane - Ergonomics and Home Workstation Guide.pdf"),
			new SeedDocument(7600L, "Remote and Hybrid Work Policy", "Corvane - Remote and Hybrid Work Policy.pdf"),
			new SeedDocument(7600L, "Travel and Expense Policy", "Corvane - Travel and Expense Policy.pdf"),
			new SeedDocument(7600L, "Leave and Time Off Policy", "Corvane - Leave and Time Off Policy.pdf"),

			// Office Guides (sources in demo-content/office-guides): same four subjects per office, for FOCUSED tests
			new SeedDocument(9100L, "Rotterdam Office Guide", "Corvane - Rotterdam Office Guide.pdf"),
			new SeedDocument(9200L, "Lisbon Office Guide", "Corvane - Lisbon Office Guide.pdf"),
			new SeedDocument(9300L, "Kraków Office Guide", "Corvane - Krakow Office Guide.pdf"),

			// Generative and Responsible AI (sources in demo-content/ai-course): one long chapter per area, in chapter order
			new SeedDocument(11510L, "AI Foundations", "Generative AI - 01 AI Foundations.pdf"),
			new SeedDocument(11510L, "How Generative AI and Large Language Models Work",
					"Generative AI - 02 Generative AI and LLMs.pdf"),
			new SeedDocument(11510L, "Choosing, Fine-Tuning and Distilling Models",
					"Generative AI - 03 Models and Fine-Tuning.pdf"),
			new SeedDocument(11520L, "Prompt Engineering", "Generative AI - 04 Prompt Engineering.pdf"),
			new SeedDocument(11520L, "Embeddings, Search and Retrieval Augmented Generation",
					"Generative AI - 05 Search and RAG.pdf"),
			new SeedDocument(11520L, "AI Agents and Agentic Workflows", "Generative AI - 06 AI Agents.pdf"),
			new SeedDocument(11520L, "Building Generative AI Applications",
					"Generative AI - 07 Building AI Applications.pdf"),
			new SeedDocument(11530L, "AI Security", "Generative AI - 08 AI Security.pdf"),
			new SeedDocument(11530L, "AI Ethics: Transparency, Accountability and Safety",
					"Generative AI - 09 AI Ethics.pdf"),
			new SeedDocument(11530L, "Fairness, Bias and the Impact of AI on Society",
					"Generative AI - 10 Fairness and Society.pdf"),
			new SeedDocument(11530L, "Data Protection, Privacy and Law for AI", "Generative AI - 11 Privacy and Law.pdf"),
			new SeedDocument(11530L, "AI Governance and Assurance", "Generative AI - 12 Governance and Assurance.pdf"),
			new SeedDocument(11520L, "Planning, Staffing and Buying AI Projects", "Generative AI - 13 AI Projects.pdf"),
			new SeedDocument(11520L, "AI in Practice: Case Studies", "Generative AI - 14 AI Case Studies.pdf"),

			// English Grammar and Usage (sources in demo-content/english-course): one long chapter per area
			new SeedDocument(12510L, "Present, Past and Future Tenses", "English Grammar - 01 Tenses.pdf"),
			new SeedDocument(12510L, "Modal Verbs", "English Grammar - 02 Modal Verbs.pdf"),
			new SeedDocument(12510L, "Conditionals, Wishes and the Subjunctive",
					"English Grammar - 03 Conditionals and Wishes.pdf"),
			new SeedDocument(12510L, "Passive Voice, Causatives and Reported Speech",
					"English Grammar - 04 Passive and Reported Speech.pdf"),
			new SeedDocument(12510L, "Gerunds, Infinitives and Participles",
					"English Grammar - 05 Gerunds and Infinitives.pdf"),
			new SeedDocument(12510L, "Phrasal Verbs", "English Grammar - 06 Phrasal Verbs.pdf"),
			new SeedDocument(12520L, "Nouns, Articles and Quantifiers",
					"English Grammar - 07 Nouns Articles Quantifiers.pdf"),
			new SeedDocument(12520L, "Pronouns, Determiners and Subject-Verb Agreement",
					"English Grammar - 08 Pronouns and Agreement.pdf"),
			new SeedDocument(12520L, "Adjectives, Adverbs and Comparison",
					"English Grammar - 09 Adjectives and Adverbs.pdf"),
			new SeedDocument(12520L, "Prepositions", "English Grammar - 10 Prepositions.pdf"),
			new SeedDocument(12530L, "Clauses, Questions and Sentence Structure",
					"English Grammar - 11 Clauses and Questions.pdf"),
			new SeedDocument(12530L, "Commonly Confused Words", "English Grammar - 12 Confused Words.pdf"),
			new SeedDocument(12530L, "Everyday Conversation and Polite English",
					"English Grammar - 13 Everyday Conversation.pdf"));

	/** Documents of the seeded organization (sources in demo-content/brightline). */
	private static final List<SeedDocument> ORGANIZATION_DOCUMENTS = List.of(
			new SeedDocument(2L, "Warehouse Safety Rules", "Brightline - Warehouse Safety Rules.pdf"),
			new SeedDocument(3L, "Packing and Shipping Guide", "Brightline - Packing and Shipping Guide.pdf"),
			new SeedDocument(4L, "Claims and Returns Procedure", "Brightline - Claims and Returns Procedure.pdf"));

	/** Documents of Petra's personal workspace (PDFs only). */
	private static final List<SeedDocument> PERSONAL_DOCUMENTS = List.of(
			new SeedDocument(5L, "Modern Java: Streams, Records, Optionals",
					"Java - 02 Modern Java Streams Records Optionals.pdf"),
			new SeedDocument(6L, "Prompting: From Vague Requests to Useful Outputs",
					"AI at Work - 02 Prompting for Useful Results.pdf"));

	/**
	 * Documents of Nina's personal workspace: a System Design lesson (PDF only) and an English lesson
	 * (source in demo-content/english-lessons).
	 */
	private static final List<SeedDocument> SECOND_PERSONAL_DOCUMENTS = List.of(
			new SeedDocument(7L, "System Design Fundamentals", "System Design - 01 System Design Fundamentals.pdf"),
			new SeedDocument(8L, "Lesson 2 – Work and Careers", "English Lessons - Lesson 2 Work.pdf"));

	private void seedAll(DocumentService documentService, DocumentRepository documentRepository, long tenantId,
			List<SeedDocument> documents) {
		for (SeedDocument seed : documents) {
			try {
				seedIfMissing(documentService, documentRepository, tenantId, seed.topicId(), seed.title(),
						seed.originalFileName(), "devdocs/" + seed.resourceFileName());
			} catch (Exception e) {
				log.error("Dev seed failed for: {}", seed.resourceFileName(), e);
			}
		}
	}

	private void seedIfMissing(DocumentService documentService, DocumentRepository documentRepository, long tenantId,
			Long topicId, String title, String originalFileName, String classpathLocation) throws Exception {

		// ---------- idempotency check ----------
		boolean exists = documentRepository.existsByTenantIdAndTopicIdAndOriginalFileName(tenantId, topicId,
				originalFileName);

		if (exists) {
			log.info("Dev seed skipped (already exists): [{}] {}", topicId, title);
			return;
		}

		ClassPathResource resource = new ClassPathResource(classpathLocation);
		if (!resource.exists()) {
			log.warn("Dev seed file not found: {}", classpathLocation);
			return;
		}

		Document doc = new Document();
		doc.setTopicId(topicId);
		doc.setTitle(title);
		doc.setOriginalFileName(originalFileName);
		doc.setContentType("application/pdf");
		doc.setFileSizeBytes(resource.contentLength());

		try {
			String checksum = HashingHelper.sha256Hex(resource.getInputStream());
			doc.setChecksum(checksum);

			try (InputStream in = resource.getInputStream()) {
				documentService.uploadDocument(doc, in);
				log.info("Dev seed uploaded: [{}] {}", topicId, title);
			}
		} catch (Exception e) {
			log.error("Dev seed file upload failed for: {}", classpathLocation, e);
		}

	}
}
