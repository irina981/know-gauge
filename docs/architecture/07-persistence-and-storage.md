# 07 – Persistence & Storage

KnowGauge uses **three stores**: the relational data (system of record) and the embeddings (pgvector) in two schemas
of one PostgreSQL database, and MinIO for the original files. The same database also holds Keycloak's schema
(ADR011).

```mermaid
flowchart LR
    subgraph app[Spring context]
        direction TB
        DS1[dataSource @Primary] --> EMF1[entityManagerFactory @Primary] --> TM1[transactionManager @Primary]
        DS1 --> FW1[flyway bean]
        DS2[vectorDataSource] --> EMF2[vectorEntityManagerFactory<br/>PU 'pgvector'] --> TM2[vectorTransactionManager]
        DS2 --> FW2[pgvectorFlyway bean]
    end
    DS1 --> MAIN[(schema knowgauge<br/>db/migration + db/dev-migration)]
    DS2 --> VEC[(schema vectors<br/>db/pgvector-migration)]
```

## Why two persistence units?

The embeddings sit in their own schema, behind their own datasource and persistence unit (`chunk_embeddings` copies
the tenant, topic, document, version and section metadata), so the vector store can later move to a dedicated vector
DB without touching the relational model. Each datasource selects its schema (`?currentSchema=knowgauge` or
`?currentSchema=vectors`), and each Flyway keeps its history in its own schema (`spring.flyway.schemas`,
`kg.pgvector.flyway.schemas`). ADR011 explains why both share one database.

The cost is **no foreign keys and no transactions across the two stores**. See
[04](04-document-ingestion.md#consistency-and-idempotency).

## Wiring

| Bean | Module | Notes |
|---|---|---|
| `mainDataSourceProperties` / `dataSource` / `entityManagerFactory` / `transactionManager` | `infra-repository-springdata-jpa` → `MainJpaConfig` | All `@Primary`. Binds `spring.datasource.*`. Scans `…infra.repository.jpa.entity`, repos in `…jpa.repository` |
| `flyway` | `MainJpaConfig` sibling `MainFlywayConfig` | `initMethod="migrate"`, binds `spring.flyway.*` (locations, schemas, baseline-on-migrate) |
| `vectorDataSourceProperties` / `vectorDataSource` / `vectorEntityManagerFactory` / `vectorTransactionManager` | `infra-vectorstore-pgvector` → `PgVectorJpaConfig` | Binds `kg.pgvector.datasource.*`. Persistence unit name `pgvector` |
| `pgvectorFlyway` | `PgVectorFlywayConfig` | Binds `kg.pgvector.flyway.*`. Can be turned off with `kg.pgvector.flyway.enabled=false` |

`KnowGaugeApplication` `@Import`s both JPA configs explicitly. Hibernate runs with `ddl-auto=validate`, so
**Flyway owns the schema** and the entities must match it exactly.

Code that writes to the vectors schema must use `@Transactional(transactionManager = "vectorTransactionManager")`
(see `IngestionVectorTransactionalServiceImpl`). Native queries in `PgVectorStore` use
`@PersistenceContext(unitName = "pgvector")`. Spring Data derived **delete** methods misbehave on the secondary
persistence unit, so `ChunkEmbeddingJpaRepository` uses explicit `@Modifying` JPQL deletes. The repository has a
comment explaining this.

## Migrations

All Flyway scripts live in `knowgauge-service-rest-api/src/main/resources/db/`:

| Location | DB | Content | Active in |
|---|---|---|---|
| `db/migration/V1__create_initial_schema.sql` | main | The whole schema: content, tenants, users, roles, invitations, settings | all profiles |
| `db/migration/V2__token_usage.sql` | main | `token_usage`: tokens of every AI call ([ADR019](../adr/ADR019-token-usage-table.md)) | all profiles |
| `db/migration/V3__more_limits.sql` | main | The limits questions per test and pages per document (ADR014) | all profiles |
| `db/migration/V4__ingestion_started_at.sql` | main | `documents.ingestion_started_at` and indexes for recovery ([ADR020](../adr/ADR020-recover-interrupted-work.md)) | all profiles |
| `db/migration/V8__token_usage_payer.sql` | main | `token_usage.content_tenant_id`; `tenant_id` is the paying tenant and may be empty ([ADR022](../adr/ADR022-who-pays-for-tokens.md)) | all profiles |
| `db/migration/V9__audit_events.sql` | main | `audit_events`: who changed which user or tenant ([ADR024](../adr/ADR024-audit-events-from-an-aspect.md)) | all profiles |
| `db/migration/V10__avoid_repeats_off_by_default.sql` | main | `tests.avoid_repeats` is off by default and for existing tests ([retrieval](05-retrieval.md#avoid-repeats)) | all profiles |
| `db/dev-migration/R__dev_workspaces.sql` | main | Organization "Brightline Logistics" (a user per role) and two personal workspaces, with topics | `local` only |
| `db/dev-migration/R__dev_seed_topics.sql` | main | Repeatable seed of a fixed-ID topic tree (tenant 1) | `local` only (added to `spring.flyway.locations`) |
| `db/dev-migration/R__dev_library_tenant.sql` | main | Makes tenant 1 the `LIBRARY` tenant "KnowGauge Samples" (ADR010), with no limits (its own value 0, ADR014) | `local` only |
| `db/pgvector-migration/V1__pgvector_and_embeddings.sql` | vector | `CREATE EXTENSION vector`, `chunk_embeddings`, indexes | all profiles |

> `V1` is the whole main schema: `V1`–`V11` were merged on 3 December 2026, before the first deployment. From the first
> deployment on, never edit `V1`–`V4` again; add new `V{n}__*.sql` files.

## Relational schema (main DB)

| Table | Key columns / constraints | Notes |
|---|---|---|
| `topics` | `parent_id` FK self (cascade), `UNIQUE(parent_id,name)`, `UNIQUE(path)`, `text_pattern_ops` index on `path` | Materialized-path tree. All queries filter by `tenant_id`; root names are unique per tenant (checked in the service, `parent_id` is NULL for roots) |
| `documents` | FK topic (cascade). `UNIQUE(topic_id, original_file_name)`, `UNIQUE(topic_id, checksum)`, status CHECK | `storage_key`, `version`, `error_message`, `ingested_at` |
| `document_sections` | FK document (cascade) | Not populated yet |
| `document_chunks` | FKs document/topic (cascade), section (set null). `UNIQUE(tenant, document, version, ordinal)` | Indexes for (tenant, doc, ver), (tenant, topic), (tenant, checksum) |
| `tests` | `name VARCHAR(200) NOT NULL` (non-blank CHECK). CHECKs on status, difficulty, coverage, cardinality, language, `question_count>0`, lifecycle ordering | `description TEXT` (nullable), `generation_params_json JSONB` |
| `test_questions` | FK test (cascade), `UNIQUE(test_id, question_index)`, status CHECK (`OK`/`NEEDS_REVIEW`), `current_version_id` FK → versions (set null) | Question **slot** ([ADR001](../adr/ADR001-review-process.md)) |
| `test_question_versions` | FK question (cascade), parent version (set null), generation and verification run (set null). `UNIQUE(question_id, version_no)`, origin CHECK | **Insert-only** content snapshots. `created_by` NULL = system |
| `test_question_version_options` | FK version (cascade), `UNIQUE(version_id, option_letter)`, letter CHECK | `text`, `correct`, `flagged`, `suggested_text`, `flag_reason`. Insert-only |
| `test_events` | FK test and question (cascade), event-type CHECK | **Append-only** history: actor, from/to version, comment, `payload_json JSONB` |
| `audit_events` | No FKs, CHECKs on action and object type, indexes on time, `(tenant_id, occurred_at)` and the object | Who changed which user or tenant, `details JSONB` with old and new values ([ADR024](../adr/ADR024-audit-events-from-an-aspect.md)). Insert-only; outlives a deleted tenant, deleted after `kg.audit.retention` |
| `generation_runs` | FK test and question (cascade), purpose/status CHECKs | One row per LLM call: model, prompt template, chunks, prompt as sent, request params, raw response, tokens, finish reason |
| `token_usage` | No FKs (`test_id`, `document_id` are plain numbers), purpose CHECK, index `(tenant_id, occurred_at)` | One row per AI call, embeddings included: tenant, user, purpose, model, tokens, cost at that moment ([ADR019](../adr/ADR019-token-usage-table.md)). `tenant_id` is the tenant that pays, never a library and NULL when nobody does; `content_tenant_id` is the processed document's ([ADR022](../adr/ADR022-who-pays-for-tokens.md)). Insert-only; only deleting the tenant removes rows |
| `test_used_chunks` / `test_covered_topics` / `test_covered_documents` | Composite PKs, cascade FKs | `@ManyToMany` join tables on `TestEntity` |
| `attempts`, `attempt_answers`, `attempt_answer_chosen_options` | Cascades, CHECKs. `attempt_answers.question_version_id` FK → versions | Written by `AttemptServiceImpl`; `uk_attempt_answers_attempt_question` also guards against a double submit |
| `test_invitations` | FK test (cascade), unique token, unique `(test_id, email)`. `attempts.invitation_id` FK (set null) with a partial unique index: one attempt per invitation | Written by `InvitationTransactionalServiceImpl`; `tests.public_token` (nullable until shared, `SharedLinkService`) and `attempts.public_token` (unique) hold the link tokens |

> **`generation_runs` and `token_usage` share data on purpose.** Each LLM call writes a row to both, with the same
> tenant, purpose, model, tokens and test. They have different purposes and are kept for different lengths of time:
> - `generation_runs` records **how a test was made**: prompt as sent, chunks, raw response. It holds the user's text,
>   so it is deleted with its test or question.
> - `token_usage` records **what was used**: limits, the usage pages and the admin list sum it. It outlives tests and
>   documents (otherwise deleting a test would lower the usage) and also counts embeddings, which have no test.
>
> Neither can replace the other ([ADR019](../adr/ADR019-token-usage-table.md), option 3). Never sum `generation_runs`
> for usage or limits.

Slots and versions reference each other (`current_version_id` ↔ `question_id`). New questions are therefore
saved in three steps inside one transaction: slot, then version 1, then the slot's pointer.

Most tables have the audit columns `created_at/updated_at/created_by/updated_by`. The insert-only tables
(`test_question_versions`, `test_question_version_options`, `test_events`) have only creation data. On the entity side
Spring Data auditing fills them (`AuditingEntityListener` on `AuditableEntity`, `AuditingConfig` in rest-api): the
current user from `ExecutionContext`, `0` (system user) for jobs, `NULL` for anonymous participants. See
[10](10-cross-cutting-concerns.md#auditing).

JSONB columns are mapped with Hypersistence `@Type(JsonType.class)` (`Map<String,Object>`, `List<Long>`).

## Vector schema (`vectors`)

```sql
chunk_embeddings(
  id, tenant_id, topic_id, document_id, document_version, section_id, chunk_id,
  chunk_checksum VARCHAR(64),         -- drift detection vs document_chunks.checksum
  embedding vector(1536) NOT NULL,
  embedding_model VARCHAR(100),
  audit columns,
  UNIQUE (tenant_id, chunk_id, embedding_model)
)
-- indexes: (tenant, document, version), (tenant, topic), (tenant, model), (tenant, chunk_id)
-- ivfflat (embedding vector_cosine_ops) WITH (lists = 100)
```

The entity maps `embedding` as `float[]` with `@JdbcTypeCode(SqlTypes.VECTOR)` and `@Array(length = 1536)`. To
change the embedding model dimension, update the migration, the entity annotation and `kg.embedding.dimension`
together.

## Object storage (MinIO)

- Bucket: `kg.storage.bucket` (`knowgauge-content`). It is created at startup by `DevDocumentSeeder` through
  `StorageService.ensureBucketExists()`, **only** in the `local` profile with `kg.dev.seed.enabled=true`. Other
  environments must create the bucket beforehand.
- Key layout: `{tenantId}/docs/by-id/{shard3}/{documentId}/v{version}/source/content` (see
  [04](04-document-ingestion.md#1-upload)).
- `MinioClient` uses an OkHttp client with connect/read/write/call timeouts from `kg.storage.*Timeout` (seconds).
- Operations: `put` (stream with known size), `download(key, OutputStream)` (streams to the HTTP response and does
  not close it), `download(key)` (returns an `InputStream` the **caller must close**), `delete`.
- Errors are translated: 5xx/IO → `StorageUnavailableException` (retryable), 404 → `StorageNotFoundException`,
  401/403 → `StorageAuthException`, other → `StorageBadRequestException`, anything else →
  `StorageUnexpectedException`.
