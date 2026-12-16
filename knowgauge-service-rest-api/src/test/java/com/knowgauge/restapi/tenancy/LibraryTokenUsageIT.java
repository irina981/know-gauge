package com.knowgauge.restapi.tenancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;

import javax.sql.DataSource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.knowgauge.core.context.ExecutionContext;
import com.knowgauge.core.model.Tenant;
import com.knowgauge.core.model.User;
import com.knowgauge.core.model.enums.TenantType;
import com.knowgauge.core.port.embedding.EmbeddingService;
import com.knowgauge.core.port.identity.IdentityProvider;
import com.knowgauge.core.port.notification.AccessChangeMailer;
import com.knowgauge.core.port.notification.InvitationMailer;
import com.knowgauge.core.port.notification.TenantInvitationMailer;
import com.knowgauge.core.port.repository.TenantRepository;
import com.knowgauge.core.port.repository.UserRepository;
import com.knowgauge.core.port.storage.StorageService;
import com.knowgauge.core.service.content.ContentScope;
import com.knowgauge.core.service.ingestion.IngestionService;
import com.knowgauge.core.service.settings.TenantSettingsService;

/**
 * Processing a library document is paid by the workspace of the user who did it and never by the library (KG-91,
 * ADR022), against real PostgreSQL; storage, the embedding provider, mail and the identity provider are mocked.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LibraryTokenUsageIT {

	private static final String ADMIN = "admin-subject";
	private static final String TOKEN_LIMIT = "kg.settings.tenant.monthly-token-limit";
	private static final int TOKENS = 100;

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
		registry.add("kg.security.mode", () -> "oidc");
		registry.add("kg.security.oidc.issuer-uri", () -> "http://localhost:1/realms/knowgauge");
		registry.add("kg.invitations.link-base-url", () -> "http://localhost");
		registry.add("kg.account.admin-emails", () -> ADMIN + "@example.com");
	}

	private static String url(String schema) {
		return "jdbc:postgresql://" + POSTGRES.getHost() + ":" + POSTGRES.getFirstMappedPort() + "/"
				+ POSTGRES.getDatabaseName() + "?currentSchema=" + schema;
	}

	@MockitoBean
	private StorageService storage;
	@MockitoBean
	private EmbeddingService embedding;
	@MockitoBean
	private InvitationMailer mailer;
	@MockitoBean
	private IdentityProvider identity;
	@MockitoBean
	private TenantInvitationMailer tenantMailer;
	@MockitoBean
	private AccessChangeMailer accessMailer;

	@Autowired
	private MockMvc mvc;
	@Autowired
	private ObjectMapper json;
	@Autowired
	private UserRepository users;
	@Autowired
	private TenantRepository tenants;
	@Autowired
	private TenantSettingsService settings;
	@Autowired
	private ContentScope contentScope;
	@Autowired
	private IngestionService ingestion;
	@Autowired
	private ExecutionContext executionContext;
	@Autowired
	@Qualifier("dataSource")
	private DataSource dataSource;

	private JdbcTemplate jdbc;
	private User admin;
	private long library;
	private long document;

	@BeforeEach
	void setUp() throws Exception {
		jdbc = new JdbcTemplate(dataSource);
		jdbc.update("DELETE FROM token_usage");
		byte[] pdf = new ClassPathResource("devdocs/AI at Work - 02 Prompting for Useful Results.pdf")
				.getContentAsByteArray();
		when(storage.put(anyString(), any(), anyLong(), any()))
				.thenReturn(new StorageService.StoredObject("key", "etag", null, pdf.length, "application/pdf"));
		when(storage.download(anyString())).thenAnswer(call -> new ByteArrayInputStream(pdf));
		when(embedding.modelName()).thenReturn("text-embedding-3-small");
		when(embedding.embed(anyList())).thenAnswer(call -> new EmbeddingService.Embedded(
				call.<List<String>>getArgument(0).stream().map(text -> vector()).toList(), TOKENS));

		mvc.perform(get("/api/me").with(user())).andExpect(status().isOk());
		admin = users.findByExternalId(ADMIN).orElseThrow();
		settings.setUnlimited(admin.getTenantId());
		library = tenants.save(Tenant.builder().type(TenantType.LIBRARY).name("Library " + System.nanoTime()).build())
				.getId();
		settings.setUnlimited(library);
		contentScope.refreshLibraries();
		long topic = read(mvc.perform(post("/api/content/topics").with(user()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"Prompting\",\"libraryTenantId\":" + library + "}"))
				.andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString());
		document = read(mvc.perform(multipart("/api/content/documents")
				.file(new MockMultipartFile("file", "prompting.pdf", "application/pdf", pdf))
				.file(new MockMultipartFile("meta", "", MediaType.APPLICATION_JSON_VALUE,
						("{\"topicId\":" + topic + "}").getBytes()))
				.with(user())).andExpect(status().is2xxSuccessful()).andReturn().getResponse().getContentAsString());
	}

	@Test
	void theAdminsWorkspacePaysForALibraryDocument() throws Exception {
		mvc.perform(post("/api/content/documents/ingestion/" + document).with(user())).andExpect(status().isOk());

		assertThat(documentStatus()).isEqualTo("INGESTED");
		assertUsage(admin.getTenantId(), admin.getId());
		assertThat(tokensShown(library)).isZero();
		assertThat(tokensShown(admin.getTenantId())).isEqualTo(TOKENS);
	}

	@Test
	void theUploadersWorkspacePaysWhenTheJobProcessesIt() throws Exception {
		executionContext.runAsSystem(library, () -> ingestion.ingest(document));

		assertUsage(admin.getTenantId(), admin.getId());
		assertThat(tokensShown(library)).isZero();
	}

	@Test
	void nobodyPaysForADocumentTheAppUploaded() throws Exception {
		jdbc.update("UPDATE documents SET created_by = ? WHERE id = ?", ExecutionContext.SYSTEM_USER_ID, document);

		executionContext.runAsSystem(library, () -> ingestion.ingest(document));

		assertThat(documentStatus()).isEqualTo("INGESTED");
		assertUsage(null, null);
		assertThat(tokensShown(library)).isZero();
		assertThat(tokensShown(admin.getTenantId())).isZero();
	}

	@Test
	void thePayingWorkspacesLimitApplies() throws Exception {
		settings.setAll(admin.getTenantId(), Map.of(TOKEN_LIMIT, "50"));
		jdbc.update("INSERT INTO token_usage (tenant_id, user_id, occurred_at, purpose, model, input_tokens, output_tokens)"
				+ " VALUES (?, ?, now() AT TIME ZONE 'UTC', 'TEST_GENERATION', 'model', 50, 0)",
				admin.getTenantId(), admin.getId());

		mvc.perform(post("/api/content/documents/ingestion/" + document).with(user()))
				.andExpect(status().is4xxClientError());

		assertThat(documentStatus()).isEqualTo("FAILED");
		verify(embedding, never()).embed(anyList());
	}

	// ---------------- helpers ----------------

	private void assertUsage(Long payer, Long userId) {
		Map<String, Object> row = jdbc.queryForMap("SELECT * FROM token_usage");
		assertThat(row.get("tenant_id")).isEqualTo(payer);
		assertThat(row.get("content_tenant_id")).isEqualTo(library);
		assertThat(row.get("user_id")).isEqualTo(userId);
		assertThat(row.get("document_id")).isEqualTo(document);
		assertThat(row.get("input_tokens")).isEqualTo((long) TOKENS);
	}

	/** As on the admins' Workspaces page. */
	private long tokensShown(long tenantId) throws Exception {
		JsonNode page = json.readTree(mvc.perform(get("/api/admin/tenants?size=100").with(user()))
				.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
		for (JsonNode tenant : page.get("content")) {
			if (tenant.get("tenantId").asLong() == tenantId) {
				return tenant.get("tokensThisMonth").asLong();
			}
		}
		throw new AssertionError("Tenant " + tenantId + " is not listed");
	}

	private String documentStatus() {
		return jdbc.queryForObject("SELECT status FROM documents WHERE id = ?", String.class, document);
	}

	private long read(String body) throws Exception {
		return json.readTree(body).get("id").asLong();
	}

	private static float[] vector() {
		float[] vector = new float[1536];
		vector[0] = 1f;
		return vector;
	}

	private static RequestPostProcessor user() {
		return jwt().jwt(token -> token.subject(ADMIN).claim("email", ADMIN + "@example.com")
				.claim("email_verified", true).claim("name", ADMIN));
	}
}
