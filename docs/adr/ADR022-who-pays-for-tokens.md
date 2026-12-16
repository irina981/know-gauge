# ADR022 - Who pays for library tokens
* Date: Dec 16, 2026
* Status: ACCEPTED
* Author: Irina Mijatovic

## Decision
**Tokens spent on a shared library count for the workspace of the user who spent them. A library never has token usage of
its own** (KG-91, amends ADR019).

`token_usage.tenant_id` is the tenant that **pays**: the tokens count towards its usage and its monthly limit. The tenant of
the processed document is kept apart in `content_tenant_id` (`V8__token_usage_payer.sql`). `UsagePayer` decides who pays for
processing a document, before the work switches to the document's tenant:

| Document | Processed by | Pays |
|---|---|---|
| A workspace's own | anyone | that workspace |
| A library's | a signed-in `ADMIN` | their workspace |
| A library's | the scheduled job | the workspace of whoever uploaded it |
| A library's | the app, without a user (sample documents, a deleted uploader) | nobody: `tenant_id` is `NULL`, no limit |

- The payer's limit is checked before the work starts; over it the document becomes `FAILED`, as before. Storage and page
  limits stay those of the document's tenant.
- Rows without a payer keep their tokens and cost: a platform cost, not shown on any page yet.
- Tests, regenerations and focus texts were right already: the user's workspace pays, whatever content they use.
- The migration moves what libraries were charged so far to the users' workspaces, or to nobody.
- In security mode `fixed` there is one configured tenant for everyone. It pays for everything, also when it is a library.

## Context
Ingestion runs in the document's tenant, which is right for its status, chunks and embeddings, but the limit check and the
usage row took the same tenant. So processing a library document was charged to the library, which has no limit, and counted
towards nobody's. The admin's tokens showed next to their name on the Users page but not on their workspace.

## Options Considered
### Option 1 (SELECTED): The workspace of whoever causes the call pays
#### Consequences
* Adopted because: one clear payer, known before the work starts, by the same rule as for tests.
* Adopted despite: the one who adds library content pays for what everyone uses. Admins' workspaces have no limit by default.

### Option 2: Split the cost over the workspaces that use the document
#### Consequences
* Rejected because: who will use it is unknown when it is processed, so past months would change, and a workspace could
  reach its limit through someone else's upload.

### Option 3: A limit for the library itself
#### Consequences
* Rejected because: it does not say who caused the cost, and one admin could use up the month for all.

## Supporting Material
* [ADR019 – Token usage table](ADR019-token-usage-table.md)
* [ADR014 – Settings per workspace](ADR014-settings-per-workspace.md)
