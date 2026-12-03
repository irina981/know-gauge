# ADR020 - Recover interrupted generations and ingestions
* Date: Dec 3, 2026
* Status: ACCEPTED
* Author: Irina Mijatovic

## Decision
`StuckStateRecoveryJob` marks tests that stay `CREATED` and documents that stay `INGESTING` longer than
`kg.recovery.stuck-after` (default 30 minutes) as `FAILED`, at startup and every `kg.recovery.interval` (10 minutes), for
all tenants, with a message that asks to try again. A test's history gets a `TEST_FAILED` event.

- Documents record when ingestion was claimed (`documents.ingestion_started_at`, `V4__ingestion_started_at.sql`); tests
  already had `generation_started_at`. An unknown start counts as too long.
- `stuck-after` must be longer than the longest normal generation; less than 5 minutes is refused at startup.
- **A late finisher does not win.** A test becomes `GENERATED`, `REQUIRES_REVIEW` or `FAILED` and a document `FAILED` only
  while it is still `CREATED` / `INGESTING`. The generation sets the status and saves its questions in one transaction
  (`finishGeneration`), the status first: if recovery came before, nothing is saved and the request gets `409`.
- The conditional update decides, never a status read before it: with open-in-view the request's persistence context still
  holds the test as it was when the generation began.
- Scheduling is on when ingestion or recovery is enabled, with two threads, so a long ingestion run does not delay recovery.

## Context
Generation and ingestion run inside requests. A restart (every update), crash or kill left their rows open for good, and a
document `INGESTING` could not be ingested again.

## Options Considered
### Option 1 (SELECTED): Fail by age, at startup and periodically
#### Consequences
* Adopted because: it is safe with several app instances, and covers hung work as well as restarts.
* Adopted despite: after a restart it takes up to `stuck-after` + `interval` until the user sees `FAILED`.

### Option 2: Fail everything open at startup
#### Consequences
* Rejected because: with two instances, starting one would fail the other's running work.

### Option 3: Background jobs with retries
#### Consequences
* Rejected because: larger; planned for v0.2. The recovery stays useful until then.

## Supporting Material
* [ADR010 – Keycloak sign-in and personal tenants](ADR010-keycloak-sign-in-and-personal-tenants.md) (the system user)
* [ADR019 – Token usage table](ADR019-token-usage-table.md) (tokens of interrupted work stay counted)
