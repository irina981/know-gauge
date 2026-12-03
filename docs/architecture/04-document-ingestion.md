# 04 – Document Ingestion

Ingestion has two separately triggered steps:

1. **Upload**: `POST /api/content/documents` stores the binary and creates a `Document` in `UPLOADED` state.
2. **Ingest**: parses, chunks and embeds the document and moves it to `INGESTED`. It is triggered either by
   `POST /api/content/documents/ingestion/{id}` or by the [scheduled ingestion job](#scheduled-ingestion-job), which
   picks up the oldest `UPLOADED` documents.

Upload and REST-triggered ingestion run synchronously on the request thread.

## 1. Upload

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant CC as ContentController
    participant DS as DocumentServiceImpl (@Transactional)
    participant DR as DocumentRepository (main DB)
    participant S as MinIoStorageService

    C->>CC: multipart: meta (JSON DocumentInput) + file
    CC->>CC: copy to temp file, SHA-256 checksum
    CC->>DS: uploadDocument(document, FileInputStream)
    DS->>DR: existsByTopicIdAndOriginalFileName / existsByTopicIdAndChecksum
    alt duplicate
        DS-->>CC: IllegalArgumentException → 400
    end
    DS->>DR: save (status=UPLOADED, version=1, tenantId from ExecutionContext)
    DS->>DS: storageKey = StorageKeyBuilder.build(tenant, docId, version)
    DS->>S: put(storageKey, stream, size, contentType)
    DS->>DR: updateStorageKey(id, key)
    DS-->>CC: Document (with etag, not persisted)
    CC-->>C: 201 Created + Location
```

**Storage key template** (`kg.storage.storage-key-template`):

```
{tenantId}/docs/by-id/{shard3}/{documentId}/v{version}/source/content
```

`shard3 = documentId % 1000`, zero-padded to 3 digits. It spreads objects across key prefixes.

**Deduplication**: per topic, by original file name and by content SHA-256. Both are enforced in the service and by
DB unique constraints (`uq_documents_topic_filename`, `uq_documents_topic_contenthash`).

> The MinIO `put` runs **inside** the DB transaction. If the commit fails after the upload succeeded, the object
> is orphaned. On `delete`, the DB row is deleted first and the MinIO object second, in the same transaction, so a
> storage failure rolls back the row deletion. See [11](11-known-issues-and-roadmap.md).

## 2. Ingest

```mermaid
sequenceDiagram
    autonumber
    participant CC as ContentController
    participant IS as IngestionServiceImpl (no tx)
    participant ITX as IngestionTransactionalServiceImpl (main tx)
    participant DS as DocumentService
    participant P as DocumentParser (PDFBox)
    participant CS as ChunkingServiceImpl
    participant SP as DocumentSplitter (LangChain4j)
    participant E as EmbeddingService (OpenAI)
    participant VTX as IngestionVectorTransactionalServiceImpl (vector tx)

    CC->>IS: ingest(documentId)
    IS->>DS: get(documentId) – must be UPLOADED or FAILED
    IS->>ITX: markIngesting – conditional UPLOADED/FAILED → INGESTING  [commit #1]
    Note over IS: 0 rows updated → DocumentIngestionConflictException (409)
    IS->>DS: download(documentId) → InputStream (MinIO)
    IS->>P: extractPages(in) – parser chosen by contentType
    IS->>CS: chunkDocument(tenant, topic, doc, version, pages, policy)
    loop each page
        CS->>SP: split(pageText, policy)
    end
    IS->>ITX: persistChunks – delete old chunks for (tenant,doc,version) + saveAll  [commit #2]
    IS->>E: embed(List<chunkText>) – batch
    IS->>VTX: persistEmbeddings – delete old (tenant,doc,version,model) + saveAll  [commit #3, vectors schema]
    IS->>ITX: markIngested  [commit #4]
    Note over IS: on any exception → ITX.markFailed(id, message) [commit], rethrow RuntimeException
```

### Parsing

`PdfPageExtractionService` (`contentType() = "application/pdf"`) loads the PDF with PDFBox 3 and runs
`PDFTextStripper` once per page. It returns one string per page, normalized: CRLF→LF, runs of spaces/tabs
collapsed, trimmed. Other content types fail with `Content type … not supported`.

### Chunking

`ChunkingPolicy` is an immutable bean built from `kg.chunking.*`:

| Property | Default | Meaning |
|---|---|---|
| `maxChunkSizeChars` | 700 | Max segment size passed to the recursive splitter |
| `overlapSizeChars` | 120 | Overlap inside a page (splitter) **and** across pages (see below) |
| `trimWhitespace` | true | Trim page text and chunk text |
| `includePageMetadata` | true | Fill `startPage` / `endPage` |

`ChunkingServiceImpl` algorithm:

1. Iterate pages (1-based `pageNumber`), split each page with
   `DocumentSplitters.recursive(maxChunkSizeChars, overlapSizeChars)`.
2. For each segment, find its `charStart` within the page with `indexOf` from a moving cursor. If the segment is
   not found, it falls back to the cursor position.
3. **Cross-page overlap**: the **last** chunk of a page gets the first `overlapSizeChars` characters of the next
   page appended. Its `endPage` becomes `page+1` and `charEnd` becomes the offset within the next page.
4. `ordinal` is a global, 1-based counter across the whole document. `checksum = SHA-256(chunkText)`.

Chunks are not linked to `DocumentSection`s yet (`sectionId = null`). Section detection is on the roadmap.

### Embedding

`OpenAiEmbeddingServiceImpl` uses LangChain4j's `OpenAiEmbeddingModel` (`text-embedding-3-small` by default):

- `embed(List<String>)` makes one `embedAll` call for **all** chunks of the document. Very large documents can hit
  provider request limits; nothing sub-batches the call yet.
- It checks that every vector has `kg.embedding.dimension` (1536) dimensions. This must match `vector(1536)` in
  the pgvector schema and `@Array(length = 1536)` on the entity.
- Provider errors are translated to typed exceptions (`EmbeddingBadRequest/Auth/RateLimited/Unavailable/Unexpected`).
  Resilience4j retry, circuit breaker and bulkhead are configured per instance (`openaiEmbedding`,
  `openaiEmbeddingBatch`). See [10](10-cross-cutting-concerns.md#resilience).

### Persisting embeddings

`ChunkEmbedding` rows copy the chunk's tenant, topic, document, version, section, chunk id and checksum, plus the
`embeddingModel` name. The model name matters because **vectors are only comparable within the same model**.
Retrieval always filters on `embedding_model = embeddingService.modelName()`.

## Scheduled ingestion job

`ScheduledIngestionJob` (core) ingests uploaded documents in the background, so clients don't have to call the
ingestion endpoint. Each run:

1. loads up to `batch-size` documents of the current tenant (`ExecutionContext.tenantId()`) in `UPLOADED` state,
   oldest `created_at` first (`DocumentService.findOldestUploaded`);
2. calls `IngestionService.ingest` for each one, sequentially, on the scheduler thread;
3. logs per-document failures and carries on with the next document. A failed document is marked `FAILED` by
   `IngestionServiceImpl` and is **not** picked up again; retry it through the REST endpoint.

A document that a REST call (or another instance) has already claimed is skipped: `markIngesting` is a conditional
update, and `ingest` throws `DocumentIngestionConflictException` when it updates no row. Spring does not start a
cron run while the previous run is still in progress.

| Property | Default | Meaning |
|---|---|---|
| `kg.ingestion.job.enabled` | `true` (`false` in `test`) | Creates the job bean and enables `@Scheduled` processing (`SchedulingConfig`) |
| `kg.ingestion.job.cron` | `0 */5 * * * *` | Spring cron expression, six fields (second minute hour day month weekday) |
| `kg.ingestion.job.batch-size` | `5` | Maximum documents ingested per run |

In `prod` they come from `KG_INGESTION_JOB_ENABLED`, `KG_INGESTION_JOB_CRON` and `KG_INGESTION_JOB_BATCH_SIZE`.

## Consistency and idempotency

- **Re-ingestion is idempotent per (document, version)**: old chunks and old embeddings (for the current model)
  are deleted before the new ones are inserted. `FAILED` documents can be re-ingested. A document
  left `INGESTING` by a restart becomes `FAILED` after `kg.recovery.stuck-after` (ADR020).
- **No distributed transaction**: the chunk commit (#2) and the embedding commit (#3) go to different databases.
  If embedding fails, the document is marked `FAILED`. The chunks stay in the main schema without embeddings until the
  next successful re-ingestion. Because retrieval reads only from the vectors schema, orphan chunks are never sampled.
- Deleting old chunks cascades (FK `ON DELETE CASCADE`) to `test_used_chunks` rows. Re-ingesting a document
  therefore erases the used-chunk history of earlier tests that used it.
- Embeddings are not deleted when a document is deleted, because the vectors schema has no FK to the main schema.
  See [11](11-known-issues-and-roadmap.md).
