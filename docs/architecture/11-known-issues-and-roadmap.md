# 11 – Known Issues, Risks & Roadmap

This page collects the gaps found while documenting the current code. Severity reflects impact on correctness or
operability, not effort.

## Correctness issues

| # | Area | Issue | Severity | Location |
|---|---|---|---|---|
| 1 | Test generation | ~~`formatChunk` wrote `topicId=` with the document ID~~ **Fixed** with ADR001 | – | `TestGenerationPromptBuilder.formatChunk` |
| 2 | Test generation | Typed errors (`LlmResponseParsingException`, `EmbeddingException`s from embedding the FOCUSED focus text) are wrapped in `RuntimeException`, so the API returns 500 instead of the mapped 400/502/507 | Medium | `TestGenerationServiceImpl.generate`, `IngestionServiceImpl.ingest` |
| 3 | Test generation | ~~Flagged SINGLE_CORRECT questions were silently dropped~~ **Fixed** by ADR001: flags no longer change the answer key, so flagged questions are kept for review | – | `VerificationResponseMapper`, `TestQuestionValidator` |
| 4 | Test generation | Default `max-consecutive-zero-progress-batches=1`: one empty batch (for example the multi-correct quota not being met) fails the whole test | Medium (config) | `application.properties` |
| 5 | Test generation | ~~Dedupe only within a batch, and every batch used the same context, so batches repeated each other's questions~~ **Fixed**: each batch gets its own chunk slice and the questions so far to avoid, and cross-batch duplicates are dropped | – | `TestGenerationServiceImpl.generateAllBatches` |
| 6 | Test generation | ~~`VerificationPromptBuilder` injected twice~~ **Fixed**: the orchestrator was rewritten around `QuestionBatchGenerator` | – | `TestGenerationServiceImpl` |
| 7 | Test generation | `enforceJsonOnly` asks for "a valid JSON **array**" while both schemas are JSON **objects** | Low | `OpenAiClientImpl.enforceJsonOnly` |
| 8 | Draft validation | Documents under **descendant** topics are not included in the source set, only documents attached directly to the selected topics, although the topic IDs are expanded | Medium (UX) | `TestDraftValidator` |
| 9 | Storage | MinIO fallback methods have return types that don't match their primary methods (`StoredObject` for `InputStream` and `void`) | Medium | `MinIoStorageService` |
| 10 | Upload | MinIO `put` runs inside the DB transaction, so a failed commit leaves an orphaned object | Low | `DocumentServiceImpl.uploadDocument` |
| 11 | Delete | Deleting a document or topic doesn't delete its embeddings (separate DB, no FK). Deleting a topic doesn't delete its MinIO objects. Orphan embeddings are filtered out by `document_id IN (...)` but still use space | Medium | `DocumentServiceImpl.delete`, `TopicServiceImpl.delete` |
| 13 | Ingestion | One `embedAll` call per document, with no sub-batching. Large documents can exceed provider request limits | Medium | `OpenAiEmbeddingServiceImpl` |
| 14 | Ingestion | Re-ingestion deletes chunks, which cascades to `test_used_chunks` of existing tests and loses their provenance. Regenerating a question of such a test then fails (502, no context) | Medium | FK `ON DELETE CASCADE` |
| 15 | API | ~~Service-level "not found" for topics and documents was mostly 400, and deletes of unknown ids returned 200~~ **Fixed** with KG-12: an unknown id, also one of another tenant, is 404 | – | `ContentController`, services |
| 16 | Tenancy | Sign-in (security mode `oidc`, ADR010) is opt-in: `fixed` stays the default, where tenant and user are fixed per deployment and the API is open. Switch prod to `oidc` (with Keycloak in `deploy/`) before a public beta | High (prod) | `application-prod.properties`, `deploy/` |
| 17 | Config | `PgVectorJpaConfig` has `@EntityScan("com.knowgauge.pgvector.repo.jpa.entity")`, a stale package. It is harmless because the EMF sets `packagesToScan` explicitly. `kg.pgvector.jpa.*` properties are not applied | Low | `PgVectorJpaConfig` |

## Structural debt

- **Synchronous long-running work**: generation and REST-triggered ingestion run inside HTTP requests (the scheduled
  ingestion job runs on the scheduler thread). Interrupted tests and documents
  become `FAILED` after a while (ADR020). Planned: async jobs or an outbox,
  worker retries and a dead-letter queue, status polling.
- **Few integration tests**: `TenantIsolationIT` covers tenant isolation on both Flyway schemas (Testcontainers); the
  core has unit tests. Next targets: `ChunkingServiceImpl`, the response mappers, the ingestion and generation pipelines.
- **`updated_by` of a switched question** is always user 1 (`TestQuestionJpaRepositoryAdapter.switchCurrentVersion`), also
  in other tenants. The events carry the real actor.
- **Schema evolution**: the migrations were merged into `V1__create_initial_schema.sql` on 3 December 2026. Add only new
  `V{n}__*.sql` from the first deployment on.
- **Unused model pieces**: `DocumentSection`, `User` and `Tenant` have no services or endpoints. `rest-client` is a placeholder.
- **Per-call `OpenAiChatModel` construction**: simple and flexible, but it rebuilds the HTTP client every call.
- **Package naming**: the backlog item to move all adapters under `com.knowgauge.infra.*` is already done.

## Roadmap (from TODO.md and code TODOs)

| Theme | Items |
|---|---|
| Retrieval | Done: `FOCUSED` similarity search (`focusQuery`). Next: a minimum similarity for FOCUSED. Avoid-repeats using `test_used_chunks`. Optional re-ranking |
| Generation | Resilience4j on the LLM adapters (retry, CB, bulkhead, timeouts). More question types (multi-select UX, short answer). Better difficulty and coverage control. A Spring AI adapter to compare with LangChain4j |
| Review workflow | **Done** ([ADR001](../adr/ADR001-review-process.md)): versions, event log, accept fix / regenerate / manual replace, and keep as is ([ADR008](../adr/ADR008-keep-question-as-is.md)). Next: LLM second opinion on manual questions, real user identity in `actorUserId` |
| Attempts | Done: start, submit and score attempts on `PUBLISHED` tests; participants take them through a shared link (name + email, no limit) or a personal email invitation (one attempt) under `/api/public` (ADR009). Next: protect the admin side and rate-limit `/api/public`, send invitations in the background, participant data retention, save answers while an attempt is running, time limits, block or archive deletes of tests with attempts, "clone to draft" to fix a published test that has attempts |
| Ingestion | Layout-aware PDF extraction, section detection, semantic Markdown-aware splitter (A/B against the recursive one), async workers |
| Tenancy & auth | Done (ADR010): Keycloak sign-in (security mode `oidc`), users and personal tenants, roles `ADMIN` / `TENANT_ADMIN` in `user_roles` (ADR012), Spring Data auditing with a system user for jobs, tenant-scoped queries everywhere, read-only `LIBRARY` tenants (admins may change them, including root topics). Admins create workspaces of any type and invite people by email; accepting moves the user (ADR015). Tenant admins of an organization invite people as admin, user or viewer and set its configuration (ADR016); what each role may do is enforced (ADR017). Sign-up through KnowGauge, Keycloak closed except for signing in (ADR018). Deleting a personal workspace deletes its account and everything in it (ADR021). Next: membership in several workspaces, deleting an organization and its users |
| API quality | Consistent validation and enum error payloads, proper 404s, storage error mapping |
| Ops | Correlation IDs, structured storage logs, LLM cost dashboard, CI pipeline, indexes and constraints review |

## Candidate ADRs

[`docs/adr/`](../adr/) contains [ADR001 – Review process](../adr/ADR001-review-process.md) (ACCEPTED). These
other decisions are already in the code and are worth recording:

1. Hexagonal architecture with one Maven module per adapter.
2. A separate PostgreSQL database for embeddings, with no cross-DB transactions.
3. Balanced random sampling instead of similarity search for test context.
4. Batch generation with token-length backoff and a zero-progress guard.
5. LLM verification of distractors that is best effort (never fails generation).
6. Structured output (JSON schema derived from example templates) gated by model-name prefix.
7. Transactional helper beans to keep external calls outside DB transactions.
