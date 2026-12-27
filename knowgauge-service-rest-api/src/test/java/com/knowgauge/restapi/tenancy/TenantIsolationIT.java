package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.method.HandlerMethod;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowgauge.core.model.ChunkEmbedding;
import com.knowgauge.core.model.DocumentChunk;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.model.TestQuestion;
import com.knowgauge.core.model.TestQuestionOption;
import com.knowgauge.core.model.TestQuestionVersion;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.AnswerCardinality;
import com.knowgauge.core.model.enums.Language;
import com.knowgauge.core.model.enums.OptionLetter;
import com.knowgauge.core.model.enums.QuestionStatus;
import com.knowgauge.core.model.enums.TestCoverageMode;
import com.knowgauge.core.model.enums.TestDifficulty;
import com.knowgauge.core.model.enums.TestStatus;
import com.knowgauge.core.model.enums.VersionOrigin;
import com.knowgauge.core.port.notification.NotificationSender;
import com.knowgauge.core.port.repository.DocumentChunkRepository;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.TestQuestionRepository;
import com.knowgauge.core.port.repository.TestRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.port.storage.StorageService.StoredObject;
import com.knowgauge.core.port.vectorstore.VectorStore;

/**
 * Two signed-in users, each TENANT_ADMIN of their own workspace: everything Ana has looks to Boris as if it did not
 * exist (404), and nothing Boris tries changes it. Runs against real PostgreSQL schemas; only storage and mail are
 * mocked. Every endpoint with an id of a tenant's resource belongs in {@link #anasResources()}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TenantIsolationIT {

	private static final String ANA = "ana-subject";
	private static final String BORIS = "boris-subject";
	private static final String MODEL = "test-embedding-model";
	private static final String NEAREST_MODEL = "nearest-test"; // its own, so other tests don't see these vectors

	/** Started before the Spring context reads its port; removed by Testcontainers after the run. */
	private static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
			DockerImageName.parse("pgvector/pgvector:pg15").asCompatibleSubstituteFor("postgres"));

	@DynamicPropertySource
	static void properties(DynamicPropertyRegistry registry) {
		POSTGRES.start();
		registry.add("spring.datasource.url", () -> url("knowgauge"));
		registry.add("spring.datasource.username", POSTGRES::getUsername);
		registry.add("spring.datasource.password", POSTGRES::getPassword);
		registry.add("kg.pgvector.datasource.url", () -> url("vectors"));
		registry.add("kg.pgvector.datasource.username", POSTGRES::getUsername);
		registry.add("kg.pgvector.datasource.password", POSTGRES::getPassword);
		registry.add("kg.storage.endpoint", () -> "http://localhost:1");
		registry.add("kg.storage.accessKey", () -> "unused");
		registry.add("kg.storage.secretKey", () -> "unused");
		// Signed-in users; tokens are mocked, so the issuer is never called.
		registry.add("kg.security.mode", () -> "oidc");
		registry.add("kg.security.oidc.issuer-uri", () -> "http://localhost:1/realms/knowgauge");
		registry.add("kg.invitations.link-base-url", () -> "http://localhost");
	}

	private static String url(String schema) {
		return "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getFirstMappedPort() + "/"
				+ POSTGRES.getDatabaseName() + "?currentSchema=" + schema;
	}

	@MockitoBean
	private StorageService storage;
	@MockitoBean
	private NotificationSender notificationSender;

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper json;
	@Autowired
	private UserRepository users;
	@Autowired
	private TestRepository tests;
	@Autowired
	private TenantRepository tenants;
	@Autowired
	private TestQuestionRepository questions;
	@Autowired
	private DocumentChunkRepository chunks;
	@Autowired
	private VectorStore vectorStore;
	@Autowired
	private PlatformTransactionManager transactionManager;
	@Autowired
	@Qualifier("vectorTransactionManager")
	private PlatformTransactionManager vectorTransactionManager;

	private long anasTenant;
	private long borisTenant;
	private long topic;
	private long document;
	private long draftTest;
	private long publishedTest;
	private long question;
	private long version;
	private long attempt;
	private long invitation;

	@BeforeAll
	void anaFillsHerWorkspace() throws Exception {
		when(storage.put(anyString(), any(), anyLong(), any()))
				.thenAnswer(inv -> new StoredObject(inv.getArgument(0), "etag", null, inv.getArgument(2), "application/pdf"));
		anasTenant = signIn(ANA);
		borisTenant = signIn(BORIS);

		topic = id(post("/api/content/topics").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ana's topic\"}"));
		document = id(multipart("/api/content/documents").file(new MockMultipartFile("file", "ana.pdf", "application/pdf",
				"Ana's document".getBytes())).file(meta("{\"topicId\":" + topic + ",\"title\":\"Ana's document\"}")));
		draftTest = saveTest("Ana's draft", TestStatus.GENERATED).getId();
		TestQuestion saved = saveQuestion(draftTest);
		question = saved.getId();
		version = saved.getCurrentVersionId();
		publishedTest = saveTest("Ana's published test", TestStatus.PUBLISHED).getId();
		saveQuestion(publishedTest);
		attempt = id(post("/api/tests/" + publishedTest + "/attempts"));
		invitation = json.readTree(mvc.perform(post("/api/tests/" + publishedTest + "/invitations").with(user(ANA))
				.contentType(MediaType.APPLICATION_JSON).content("{\"emails\":[\"guest@example.com\"]}"))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get(0).get("id").asLong();
	}

	// ---------------- Boris gets 404 ----------------

	private record Call(HttpMethod method, String path, String body) {
		@Override
		public String toString() {
			return method + " " + path.replaceAll("\\d+", "{id}");
		}
	}

	private static Call call(HttpMethod method, String path) {
		return new Call(method, path, null);
	}

	private static Call call(HttpMethod method, String path, String body) {
		return new Call(method, path, body);
	}

	Stream<Call> anasReads() {
		return Stream.of("/api/content/topics/" + topic, "/api/content/topics/descendants/" + topic,
				"/api/content/documents/" + document, "/api/content/documents/" + document + "/content",
				"/api/tests/" + draftTest, "/api/tests/" + draftTest + "/questions",
				"/api/tests/" + draftTest + "/has-attempts", "/api/tests/" + draftTest + "/events",
				"/api/tests/" + draftTest + "/generation-runs",
				"/api/tests/" + draftTest + "/questions/" + question + "/versions", "/api/attempts/" + attempt,
				"/api/tests/" + publishedTest + "/invitations").map(path -> call(HttpMethod.GET, path));
	}

	Stream<Call> anasResources() {
		String reviewAction = "{\"expectedCurrentVersionId\":" + version + ",\"comment\":\"Boris\"}";
		String options = "{\"A\":{\"text\":\"a\",\"correct\":true},\"B\":{\"text\":\"b\",\"correct\":false},"
				+ "\"C\":{\"text\":\"c\",\"correct\":false},\"D\":{\"text\":\"d\",\"correct\":false}}";
		String questionPath = "/api/tests/" + draftTest + "/questions/" + question;
		String generation = "{\"name\":\"Boris\",\"questionCount\":1,\"difficulty\":\"MEDIUM\",\"%s\":[%d]}";
		return Stream.concat(anasReads(), Stream.of(
				call(HttpMethod.PUT, "/api/content/topics/" + topic, "{\"name\":\"Taken over\"}"),
				call(HttpMethod.POST, "/api/content/topics", "{\"name\":\"Below Ana's\",\"parentId\":" + topic + "}"),
				call(HttpMethod.DELETE, "/api/content/topics/" + topic),
				call(HttpMethod.POST, "/api/content/documents/ingestion/" + document),
				call(HttpMethod.DELETE, "/api/content/documents/" + document),
				call(HttpMethod.POST, "/api/tests", generation.formatted("topicIds", topic)),
				call(HttpMethod.POST, "/api/tests", generation.formatted("documentIds", document)),
				call(HttpMethod.POST, questionPath + "/accept-fix", reviewAction),
				call(HttpMethod.POST, questionPath + "/dismiss-flags", reviewAction),
				call(HttpMethod.POST, questionPath + "/regenerate", reviewAction),
				call(HttpMethod.POST, questionPath + "/manual-replace", "{\"expectedCurrentVersionId\":" + version
						+ ",\"questionText\":\"Which one did Boris write?\",\"options\":" + options + "}"),
				call(HttpMethod.PUT, "/api/tests/" + draftTest + "/details", "{\"name\":\"Taken over\"}"),
				call(HttpMethod.POST, "/api/tests/" + draftTest + "/publish"),
				call(HttpMethod.POST, "/api/tests/" + publishedTest + "/unpublish"),
				call(HttpMethod.POST, "/api/tests/" + publishedTest + "/shared-link"),
				call(HttpMethod.POST, "/api/tests/" + publishedTest + "/attempts"),
				call(HttpMethod.POST, "/api/attempts/" + attempt + "/submit", "{\"answers\":[]}"),
				call(HttpMethod.POST, "/api/tests/" + publishedTest + "/invitations", "{\"emails\":[\"x@example.com\"]}"),
				call(HttpMethod.POST, "/api/tests/" + publishedTest + "/invitations/" + invitation + "/resend"),
				call(HttpMethod.DELETE, "/api/tests/" + draftTest)));
	}

	@ParameterizedTest
	@MethodSource("anasResources")
	void isNotFoundForBoris(Call call) throws Exception {
		// The handler check tells a missing resource from a mistyped path, which is 404 too.
		mvc.perform(with(call, BORIS)).andExpect(status().isNotFound())
				.andExpect(result -> assertThat(result.getHandler()).isInstanceOf(HandlerMethod.class));

		verify(storage, never()).delete(anyString());
		verify(storage, never()).download(anyString(), any());
		assertAnasDataIsUntouched();
	}

	/** Otherwise a wrong path would also give 404. */
	@ParameterizedTest
	@MethodSource("anasReads")
	void isFoundForAna(Call call) throws Exception {
		mvc.perform(with(call, ANA)).andExpect(status().isOk());
	}

	@Test
	void borisCannotUploadIntoAnasTopic() throws Exception {
		mvc.perform(multipart("/api/content/documents")
				.file(new MockMultipartFile("file", "boris.pdf", "application/pdf", "Boris".getBytes()))
				.file(meta("{\"topicId\":" + topic + "}")).with(user(BORIS))).andExpect(status().isNotFound());

		verify(storage, never()).put(anyString(), any(), anyLong(), any());
	}

	@Test
	void borisCannotUseAnasQuestionThroughHisOwnTest() throws Exception {
		long borisTest = saveTest(borisTenant, "Boris's test", TestStatus.GENERATED).getId();
		try {
			mvc.perform(get("/api/tests/" + borisTest + "/questions/" + question + "/versions").with(user(BORIS)))
					.andExpect(status().isNotFound());
		} finally {
			tests.deleteByTenantIdAndId(borisTenant, borisTest);
		}
	}

	// ---------------- lists ----------------

	@Test
	void borisListsNothingOfAnas() throws Exception {
		for (String path : List.of("/api/content/topics/roots", "/api/content/topics/children/" + topic,
				"/api/content/topics/ingested-document-counts", "/api/tests", "/api/attempts",
				"/api/attempts?testId=" + publishedTest)) {
			mvc.perform(get(path).with(user(BORIS))).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
		}
		mvc.perform(get("/api/content/documents/all/" + topic).with(user(BORIS))).andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)));
	}

	@Test
	void borisCannotSwitchToAnasTenant() throws Exception {
		mvc.perform(get("/api/tests").header("X-KG-Tenant", anasTenant).with(user(BORIS)))
				.andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/tenants").with(user(BORIS))).andExpect(status().isForbidden());
	}

	@Test
	void borisSeesNoAuditEventsOfAnas() throws Exception {
		mvc.perform(get("/api/admin/audit-events").with(user(BORIS))).andExpect(status().isForbidden());
		mvc.perform(get("/api/tenant/audit-events").header("X-KG-Tenant", anasTenant).with(user(BORIS)))
				.andExpect(status().isForbidden());

		Tenant borisWorkspace = tenants.findById(borisTenant).orElseThrow();
		TenantType type = borisWorkspace.getType();
		borisWorkspace.setType(TenantType.ORGANIZATION);
		tenants.save(borisWorkspace);
		try {
			JsonNode events = json.readTree(mvc.perform(get("/api/tenant/audit-events?size=100").with(user(BORIS)))
					.andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("content");
			assertThat(events).isNotEmpty()
					.allSatisfy(event -> assertThat(event.get("tenantId").asLong()).isEqualTo(borisTenant));
			// Asking for another tenant by parameter changes nothing.
			mvc.perform(get("/api/tenant/audit-events?tenantId=" + anasTenant).with(user(BORIS)))
					.andExpect(status().isOk()).andExpect(jsonPath("$.content[0].tenantId").value(borisTenant));
		} finally {
			borisWorkspace.setType(type);
			tenants.save(borisWorkspace);
		}
	}

	/** A question that cites another tenant's passage (which none should) never names its document (KG-96). */
	@Test
	void borisQuestionNeverNamesAnasDocument() throws Exception {
		long chunk = chunks.save(DocumentChunk.builder().tenantId(anasTenant).topicId(topic).documentId(document)
				.documentVersion(1).ordinal(0).chunkText("Ana's text").startPage(3).endPage(4).build()).getId();
		long anasTest = saveTest("Ana's cited test", TestStatus.GENERATED).getId();
		long borisTest = saveTest(borisTenant, "Boris's cited test", TestStatus.GENERATED).getId();
		try {
			saveQuestion(anasTenant, anasTest, List.of(chunk));
			saveQuestion(borisTenant, borisTest, List.of(chunk));

			mvc.perform(get("/api/tests/" + anasTest + "/questions").with(user(ANA))).andExpect(status().isOk())
					.andExpect(jsonPath("$[0].sources[0].documentTitle").value("Ana's document"))
					.andExpect(jsonPath("$[0].sources[0].startPage").value(3));
			mvc.perform(get("/api/tests/" + borisTest + "/questions").with(user(BORIS))).andExpect(status().isOk())
					.andExpect(jsonPath("$[0].sources[0].chunkId").value(chunk))
					.andExpect(jsonPath("$[0].sources[0].documentId").isEmpty())
					.andExpect(jsonPath("$[0].sources[0].documentTitle").isEmpty());
		} finally {
			tests.deleteByTenantIdAndId(anasTenant, anasTest);
			tests.deleteByTenantIdAndId(borisTenant, borisTest);
			new TransactionTemplate(transactionManager).executeWithoutResult(
					tx -> chunks.deleteByTenantIdAndDocumentIdAndDocumentVersion(anasTenant, document, 1));
		}
	}

	/** Avoid repeats (KG-98): which chunks count as used, by their text, and only for the workspace's own tests. */
	@Test
	void usedChunksAreThoseOfTheWorkspacesOwnTests() throws Exception {
		when(storage.put(anyString(), any(), anyLong(), any()))
				.thenAnswer(inv -> new StoredObject(inv.getArgument(0), "etag", null, inv.getArgument(2), "application/pdf"));
		long copyDocument = id(multipart("/api/content/documents")
				.file(new MockMultipartFile("file", "copy.pdf", "application/pdf", "A copy".getBytes()))
				.file(meta("{\"topicId\":" + topic + ",\"title\":\"A copy\"}")));
		long used = saveChunk(document, 0, "same text");
		long copy = saveChunk(copyDocument, 0, "same text");
		long replaced = saveChunk(document, 1, "cited by an old version");
		long failed = saveChunk(document, 2, "cited by a failed test");
		List<Long> documents = List.of(document, copyDocument);
		long readyTest = saveTest("Ana's ready test", TestStatus.REQUIRES_REVIEW).getId();
		long failedTest = saveTest("Ana's failed test", TestStatus.FAILED).getId();
		try {
			TestQuestion ready = saveQuestion(anasTenant, readyTest, List.of(replaced));
			TestQuestionVersion next = ready.getCurrentVersion();
			next.setId(null);
			next.setVersionNo(2);
			next.setSourceChunkIds(List.of(used));
			new TransactionTemplate(transactionManager).executeWithoutResult(tx -> questions.switchCurrentVersion(
					anasTenant, ready.getId(), ready.getCurrentVersionId(), questions.insertVersion(next).getId(),
					QuestionStatus.OK));
			saveQuestion(anasTenant, failedTest, List.of(failed));

			List<String> text = List.of("Which answer is Ana's?");
			assertThat(questions.findQuestionTextsByUsedChunk(anasTenant, documents))
					.isEqualTo(Map.of(used, text, copy, text));
			assertThat(questions.findQuestionTextsByUsedChunk(anasTenant, List.of(copyDocument)))
					.isEqualTo(Map.of(copy, text));
			assertThat(questions.findQuestionTextsByUsedChunk(borisTenant, documents)).isEmpty();

			tests.deleteByTenantIdAndId(anasTenant, readyTest);
			assertThat(questions.findQuestionTextsByUsedChunk(anasTenant, documents)).isEmpty();
		} finally {
			tests.deleteByTenantIdAndId(anasTenant, readyTest);
			tests.deleteByTenantIdAndId(anasTenant, failedTest);
			new TransactionTemplate(transactionManager).executeWithoutResult(tx -> documents.forEach(
					d -> chunks.deleteByTenantIdAndDocumentIdAndDocumentVersion(anasTenant, d, 1)));
			mvc.perform(request(HttpMethod.DELETE, "/api/content/documents/" + copyDocument).with(user(ANA)));
		}
	}

	private long saveChunk(long documentId, int ordinal, String text) {
		return chunks.save(DocumentChunk.builder().tenantId(anasTenant).topicId(topic).documentId(documentId)
				.documentVersion(1).ordinal(ordinal).chunkText(text).checksum(text).build()).getId();
	}

	/** Deleting a workspace takes no resource id of a tenant's own (ADR021): only an ADMIN names one. */
	@Test
	void borisCannotDeleteAnasWorkspace() throws Exception {
		mvc.perform(request(HttpMethod.DELETE, "/api/admin/tenants/" + anasTenant).with(user(BORIS)))
				.andExpect(status().isForbidden());
		mvc.perform(request(HttpMethod.DELETE, "/api/tenant").header("X-KG-Tenant", anasTenant).with(user(BORIS)))
				.andExpect(status().isForbidden());

		verify(storage, never()).delete(anyString());
		assertAnasDataIsUntouched();
	}

	/**
	 * Removing a user (KG-65) names a user of the caller's own organization: Boris, tenant admin of an organization for
	 * this test, does not find Ana.
	 */
	@Test
	void borisCannotRemoveAna() throws Exception {
		Tenant borisWorkspace = tenants.findById(borisTenant).orElseThrow();
		TenantType type = borisWorkspace.getType();
		borisWorkspace.setType(TenantType.ORGANIZATION);
		tenants.save(borisWorkspace);
		try {
			long ana = users.findByExternalId(ANA).orElseThrow().getId();
			mvc.perform(request(HttpMethod.DELETE, "/api/tenant/users/" + ana).with(user(BORIS)))
					.andExpect(status().isNotFound());
			assertThat(users.findByExternalId(ANA)).isPresent();
		} finally {
			borisWorkspace.setType(type);
			tenants.save(borisWorkspace);
		}
	}

	/** Deactivating and reactivating (KG-73) also name a user of the caller's own organization only. */
	@Test
	void borisCannotDeactivateAna() throws Exception {
		Tenant borisWorkspace = tenants.findById(borisTenant).orElseThrow();
		TenantType type = borisWorkspace.getType();
		borisWorkspace.setType(TenantType.ORGANIZATION);
		tenants.save(borisWorkspace);
		try {
			long ana = users.findByExternalId(ANA).orElseThrow().getId();
			for (String action : List.of("deactivate", "activate")) {
				mvc.perform(request(HttpMethod.POST, "/api/tenant/users/" + ana + "/" + action).with(user(BORIS)))
						.andExpect(status().isNotFound());
			}
			assertThat(users.findByExternalId(ANA).orElseThrow().isActive()).isTrue();
		} finally {
			borisWorkspace.setType(type);
			tenants.save(borisWorkspace);
		}
	}

	/** Changing a role (KG-75) also names a user of the caller's own organization only. */
	@Test
	void borisCannotChangeAnasRole() throws Exception {
		Tenant borisWorkspace = tenants.findById(borisTenant).orElseThrow();
		TenantType type = borisWorkspace.getType();
		borisWorkspace.setType(TenantType.ORGANIZATION);
		tenants.save(borisWorkspace);
		try {
			User ana = users.findByExternalId(ANA).orElseThrow();
			mvc.perform(request(HttpMethod.PUT, "/api/tenant/users/" + ana.getId() + "/role")
					.contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"TENANT_VIEWER\"}").with(user(BORIS)))
					.andExpect(status().isNotFound());
			assertThat(users.findByExternalId(ANA).orElseThrow().getRoles()).isEqualTo(ana.getRoles());
		} finally {
			borisWorkspace.setType(type);
			tenants.save(borisWorkspace);
		}
	}

	@Test
	void withoutATokenNothingIsRead() throws Exception {
		mvc.perform(get("/api/tests/" + draftTest)).andExpect(status().isUnauthorized());
	}

	// ---------------- vectors and storage ----------------

	/** Even with the ids of Ana's documents, the store returns only vectors of the tenants it is asked for. */
	@Test
	void vectorsOfAnasDocumentsAreNotReturnedForBoris() {
		float[] vector = new float[1536];
		vector[0] = 1f;
		long chunk = 1L;
		vectorStore.save(ChunkEmbedding.builder().tenantId(anasTenant).topicId(topic).documentId(document)
				.documentVersion(1).chunkId(chunk).chunkChecksum("c").embedding(vector).embeddingModel(MODEL).build());
		List<Long> documents = List.of(document);

		assertThat(vectorStore.findNearest(List.of(anasTenant), documents, vector, MODEL, 5, List.of())).hasSize(1);
		assertThat(vectorStore.findCandidates(List.of(anasTenant), documents, 5, MODEL, List.of())).hasSize(1);
		assertThat(vectorStore.loadDocChunkCounts(List.of(anasTenant), MODEL, documents, List.of())).hasSize(1);
		// Chunks to avoid (KG-98)
		assertThat(vectorStore.findCandidates(List.of(anasTenant), documents, 5, MODEL, List.of(chunk))).isEmpty();
		assertThat(vectorStore.loadDocChunkCounts(List.of(anasTenant), MODEL, documents, List.of(chunk))).isEmpty();

		List<Long> boris = List.of(borisTenant);
		assertThat(vectorStore.findNearest(boris, documents, vector, MODEL, 5, List.of())).isEmpty();
		assertThat(vectorStore.findNearest(boris, documents, vector, MODEL, 5, List.of(chunk))).isEmpty();
		assertThat(vectorStore.findCandidates(boris, documents, 5, MODEL, List.of())).isEmpty();
		assertThat(vectorStore.loadDocChunkCounts(boris, MODEL, documents, List.of())).isEmpty();
		assertThat(vectorStore.findByTenantIdAndChunkIdAndEmbeddingModel(borisTenant, chunk, MODEL)).isEmpty();
		Long deleted = new TransactionTemplate(vectorTransactionManager)
				.execute(tx -> vectorStore.deleteByTenantIdAndChunkId(borisTenant, chunk));
		assertThat(deleted).isZero();
	}

	/** Avoid repeats (KG-98): the limit holds for the unused and for the used chunks, and the nearest comes first. */
	@Test
	void theNearestUnusedAndUsedChunksComeFromOneQuery() {
		List<Long> documents = List.of(document);
		for (int i = 1; i <= 6; i++) { // chunk 101 is the closest, 106 the farthest
			float[] vector = new float[1536];
			vector[0] = 1f;
			vector[1] = i / 10f;
			vectorStore.save(ChunkEmbedding.builder().tenantId(anasTenant).topicId(topic).documentId(document)
					.documentVersion(1).chunkId(100L + i).chunkChecksum("n" + i).embedding(vector)
					.embeddingModel(NEAREST_MODEL).build());
		}
		float[] query = new float[1536];
		query[0] = 1f;

		assertThat(vectorStore.findNearest(List.of(anasTenant), documents, query, NEAREST_MODEL, 2, List.of()))
				.extracting(ChunkEmbedding::getChunkId).containsExactly(101L, 102L);
		assertThat(vectorStore.findNearest(List.of(anasTenant), documents, query, NEAREST_MODEL, 2,
				List.of(101L, 102L, 104L))).extracting(ChunkEmbedding::getChunkId)
				.containsExactly(101L, 102L, 103L, 105L);
	}

	@Test
	void storageKeysStartWithTheTenant() throws Exception {
		mvc.perform(get("/api/content/documents/" + document + "/content").with(user(ANA))).andExpect(status().isOk());

		verify(storage).download(startsWith(anasTenant + "/"), any());
	}

	// ---------------- helpers ----------------

	private void assertAnasDataIsUntouched() throws Exception {
		mvc.perform(get("/api/content/topics/" + topic).with(user(ANA))).andExpect(jsonPath("$.name").value("Ana's topic"));
		mvc.perform(get("/api/content/documents/" + document).with(user(ANA)))
				.andExpect(jsonPath("$.status").value("UPLOADED"));
		mvc.perform(get("/api/tests/" + draftTest).with(user(ANA))).andExpect(jsonPath("$.name").value("Ana's draft"))
				.andExpect(jsonPath("$.status").value("GENERATED"));
		mvc.perform(get("/api/tests/" + publishedTest).with(user(ANA)))
				.andExpect(jsonPath("$.status").value("PUBLISHED"));
		mvc.perform(get("/api/attempts/" + attempt).with(user(ANA))).andExpect(status().isOk());
		assertThat(questions.findByTenantIdAndId(anasTenant, question).orElseThrow().getCurrentVersionId())
				.isEqualTo(version);
	}

	private long signIn(String subject) throws Exception {
		mvc.perform(get("/api/me").with(user(subject))).andExpect(status().isOk());
		User user = users.findByExternalId(subject).orElseThrow();
		return user.getTenantId();
	}

	private static MockMultipartFile meta(String content) {
		return new MockMultipartFile("meta", "", "application/json", content.getBytes());
	}

	private static RequestPostProcessor user(String subject) {
		return jwt().jwt(token -> token.subject(subject).claim("email", subject + "@example.com")
				.claim("email_verified", true).claim("name", subject));
	}

	private MockHttpServletRequestBuilder with(Call call, String subject) {
		MockHttpServletRequestBuilder builder = request(call.method(), call.path()).with(user(subject));
		return call.body() == null ? builder : builder.contentType(MediaType.APPLICATION_JSON).content(call.body());
	}

	/** Performs it as Ana and returns the created resource's id. */
	private long id(MockHttpServletRequestBuilder builder) throws Exception {
		String body = mvc.perform(builder.with(user(ANA))).andExpect(status().isCreated()).andReturn().getResponse()
				.getContentAsString();
		return json.readTree(body).findValue("id").asLong();
	}

	private com.knowgauge.core.model.Test saveTest(String name, TestStatus status) {
		return saveTest(anasTenant, name, status);
	}

	private com.knowgauge.core.model.Test saveTest(long tenant, String name, TestStatus status) {
		return tests.save(com.knowgauge.core.model.Test.builder().tenantId(tenant).name(name).status(status)
				.difficulty(TestDifficulty.MEDIUM).coverageMode(TestCoverageMode.BALANCED_PER_DOC_CHUNKS)
				.avoidRepeats(false).questionCount(1).minMultipleCorrectQuestionsCount(0)
				.answerCardinality(AnswerCardinality.SINGLE_CORRECT).language(Language.EN).generationParams(Map.of())
				.build());
	}

	private TestQuestion saveQuestion(long testId) {
		return saveQuestion(anasTenant, testId, List.of());
	}

	private TestQuestion saveQuestion(long tenant, long testId, List<Long> sourceChunkIds) {
		TestQuestionVersion content = new TestQuestionVersion();
		content.setTenantId(tenant);
		content.setVersionNo(1);
		content.setOrigin(VersionOrigin.GENERATED);
		content.setQuestionText("Which answer is Ana's?");
		content.setSourceChunkIds(sourceChunkIds);
		content.setCreatedAt(Instant.now());
		for (OptionLetter letter : OptionLetter.values()) {
			content.addOption(TestQuestionOption.builder().letter(letter).text("Option " + letter)
					.correct(letter == OptionLetter.A).build());
		}
		TestQuestion slot = TestQuestion.builder().tenantId(tenant).testId(testId).questionIndex(0)
				.status(QuestionStatus.OK).currentVersion(content).build();
		return questions.saveNewWithInitialVersions(List.of(slot)).get(0);
	}
}
