# ADR019 - Token usage in a table of its own
* Date: Dec 3, 2026
* Status: ACCEPTED
* Author: Irina Mijatovic

## Decision
**Every AI call writes its tokens to `token_usage`** (`V2__token_usage.sql`) right after the call, in a transaction of its
own (`TokenUsageRecorder`): tenant, user, time, purpose (`TEST_GENERATION`, `REGENERATION`, `VERIFICATION`, `EMBEDDING`),
model, tokens, cost at that moment, test and document.

- The monthly limit, the usage page and the admin list **sum this table**, no longer `generation_runs`, which stay the
  record of how a test was made and go with it.
- `test_id` and `document_id` have no foreign keys: **deleting a test or document never lowers what was used**. Only
  deleting the tenant removes its rows.
- **Embeddings count too**, also towards the limit: ingestion checks it first. Over the limit the document becomes `FAILED`
  (so the scheduled job does not pick it again and again) and can be processed later.
- The user is the one who caused the call. For the scheduled ingestion it is whoever uploaded the document.
  *Changed by ADR022 (KG-91): the tenant is the one that pays, which for a library document is the user's, never the library.*
- The cost is stored with the prices of that moment. Calls of a model without a price store none and are priced with
  today's price once there is one.

**Usage per user** comes from the same table:
- Settings → Usage shows the user's **own** part in an organization, and the workspace's storage and tokens, which the
  limits count, apart. A personal workspace shows its whole usage, as before.
- The Users page shows each user's tests and tokens this month to the tenant admins.
- Tests of an organization show who created them (`TestDto.createdByName`).

## Context
The limit summed `generation_runs`, which are deleted with their test: generating, deleting and repeating never reached
it. Embeddings were not counted, and everyone in an organization saw the workspace's usage as their own.

## Options Considered
### Option 1 (SELECTED): A usage table written at each call
#### Consequences
* Adopted because: it counts at once, survives deletes and holds calls that have no test.
* Adopted despite: a running generation may go over the limit, as before (it is checked when work starts).
* Adopted despite: an embedding token counts like a chat token, though it costs far less.

### Option 2: A table filled by a scheduled job
#### Consequences
* Rejected because: limits would lag, and a test created and deleted between two runs would not be counted.

### Option 3: Keep generation_runs when their test is deleted
#### Consequences
* Rejected because: they hold prompts with the user's text, and embeddings have no test.

## Supporting Material
* [ADR014 – Settings per workspace](ADR014-settings-per-workspace.md)
* [ADR016 – Tenant admins manage their organization](ADR016-tenant-admins-manage-their-organization.md)
