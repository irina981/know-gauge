# ADR021 - Delete a personal workspace with its account
* Date: Dec 4, 2026
* Status: ACCEPTED
* Author: Irina Mijatovic

## Decision
A personal workspace and its user's account are one thing: deleting the workspace deletes the account, for good, with
everything in it. Deleting an organization deletes the accounts of all its members too (KG-51): a user is a member of
exactly one workspace and cannot stay without one. A shared library is never deleted.

**Who**
- The owner deletes their own personal workspace: `DELETE /api/tenant`. The owner is `tenants.owner_user_id`; being
  `TENANT_ADMIN` is not enough.
- A `TENANT_ADMIN` of an organization deletes it, with every member, themselves included: `DELETE /api/tenant`.
  Members with other roles may not.
- An `ADMIN` deletes any personal workspace or organization: `DELETE /api/admin/tenants/{id}`.
- `RolePermissions.requireDeleteTenant` decides (`403` otherwise). Unlike the other checks it also refuses work without a
  signed-in user, so nothing is deleted in security mode `fixed`.
- A library is `409` (`TenantDeletionConflictException`), an unknown id `404`.
- An application admin's account is never deleted (KG-70), so neither is a workspace an `ADMIN` works in or owns:
  `409` on both endpoints, and `deleteLeftTenant` keeps it. An organization with an `ADMIN` among its members is
  therefore not deleted either. `GET /api/admin/tenants` marks it with `adminAccount`.

**What goes**
- Hard delete, nothing kept for undoing it:
  - every row with the tenant's `tenant_id`: topics, documents, chunks, tests with their questions, versions, events,
    generation runs, attempts, answers, shared links and invitations;
  - the workspace invitations and the tenant's settings;
  - its embeddings (`vectors` schema);
  - its documents' files in MinIO.
  - the users' Keycloak users with their sessions (`IdentityProvider.deleteUser`, KG-52), so they can no longer sign
    in. Without a configured identity provider (no client secret) this step is skipped with a warning.
- Participants' attempts are the workspace's data and go with it: their result links (`/r/{token}`) stop working.
- Soft deleted (KG-80): the tenant and the users whose tenant it is keep their rows, marked `deleted`
  (`updated_at` / `updated_by` record when and by whom), with their email, names and roles. `@SQLRestriction` on
  `UserEntity` and `TenantEntity` leaves them out of every JPA query, admin lists included; native SQL must filter
  `deleted = false` itself. The tenant's
  `token_usage` (ADR019) stays too, so AI cost totals do not change. The ids other rows name keep resolving, and
  the kept email and name must be on the privacy page (KG-54).

**Order**
- `TenantDeletionServiceImpl` is not transactional. It deletes the Keycloak users first, then the embeddings (vector
  transaction), then the files, then all rows in one short transaction of the main schema
  (`TenantRepository.deleteWithUsersAndContent`).
- Whatever fails stops the deletion before the rows: the tenant is still there, and the same call can simply be
  repeated. A file or Keycloak user that is already gone counts as deleted.
- The Keycloak user goes first: if Keycloak fails, nothing is deleted and the owner can still sign in and try again. If
  a later step fails, the owner's token works until it expires, and after that an `ADMIN` repeats the deletion.
- Every user whose account goes with the workspace is emailed, the one who deleted it included (KG-79). The addresses are
  read before the deletion, but the emails go out after the rows are gone: one sent earlier would be wrong if a step fails.
- Content tables have no foreign key to `tenants` (V1), so the repository deletes the parents (`tests`, `topics`) by
  `tenant_id` and lets `ON DELETE CASCADE` take the children. `TenantDeletionIT` checks every table with a `tenant_id`
  column, so a table added later is covered without changing the test.

**Tokens of deleted users**
- An access token stays valid until it expires (5 minutes in the realm), and the first request with an unknown subject
  creates a new user and workspace (ADR010). Signing in with a deleted user's subject is therefore
  refused (`401`) for good: the user's row stays, marked deleted (KG-80). `AccountResolver.forgetDeleted` drops the
  cached user, so the refusal starts at once. A new sign-up with the same email gets a new subject and is not affected.

**Leaving a personal workspace by joining another** (KG-68, changes ADR015)
- A user is a member of exactly one workspace, so no workspace should stay behind without users. After accepting a
  workspace invitation commits, `TenantMembershipServiceImpl` deletes the workspace the user left
  (`TenantDeletionService.deleteLeftTenant`), with everything above except an account: the user keeps theirs.
- Only a personal workspace the user owned and that has no users left; an organization they leave keeps its content.
- No role check: the user has already moved. A failure is logged and does not undo the join; the workspace then stays
  until an `ADMIN` deletes it. Personal workspaces left before this change are deleted the same way, by an `ADMIN`.
- The invitation email says so, and the UI's join page must warn before accepting.

**Leaving an organization** (KG-77)
- A member leaves their organization, whatever their role: `POST /api/me/leave`, from Settings → Profile. A user has
  one workspace and cannot stay without one, so leaving deletes their account, not a workspace: the Keycloak user
  first, then the `users` row is soft deleted (`updated_by` = the user), in one short transaction
  (`TenantMemberRemovalServiceImpl.leave`). Their tokens are refused at once, as above.
- Everything they created stays in the organization: topics, documents, tests, attempts, invitations, events and
  token usage. The `created_by` ids keep naming the kept row, so the API still gives the creator's name, with
  `createdByLeft` on tests (`UserRepository.findDeletedUserName`); the UI shows "Name (left)".
- `409` (`TenantMemberRemovalConflictException`) for the last `TENANT_ADMIN` (another one comes from an invitation as
  `TENANT_ADMIN` or a role change, KG-75), for a personal workspace (deleted, not left), for an `ADMIN` (KG-70) and,
  as for removing (KG-65, below), for a user who created tests that have attempts.
  Refused without a signed-in user (mode `fixed`).
- Two last admins leaving at the same moment could both pass the check; the organization is then left without a
  tenant admin until an `ADMIN` invites one. Accepted for now: rare, and recoverable.

**Removing a user from an organization** (KG-65)
- A `TENANT_ADMIN` removes a user of their own organization: `DELETE /api/tenant/users/{id}`, from the row's actions
  menu on the Users page. The same as leaving, done by someone else: both endpoints stay (leaving is for every role,
  `/api/tenant/**` for tenant admins only), and both call one service, `TenantMemberRemovalServiceImpl`: `leave()` and
  `remove(userId)` only find the user and check the caller, then share one `removeMember` with the same rules and the
  same deletion; only the wording of a refusal differs. The Keycloak user goes first, then the `users` row is soft deleted with `updated_by` = the tenant admin. Their tokens
  are refused at once, and everything they created stays in the organization.
- Only users of the caller's own organization: another workspace's user is `404`, like an unknown id. An `ADMIN`
  viewing a workspace (ADR013) removes no one there (`403`), and there is no `/api/admin` variant.
- `409` (`TenantMemberRemovalConflictException`) for yourself (leave instead), the last `TENANT_ADMIN`, an `ADMIN`
  (KG-70) and a user who created tests that have attempts: their results would name someone who is gone, so such a
  user is deactivated instead (KG-73). `TenantUserDto.hasTestsWithAttempts` lets the UI disable the action beforehand.

## Context
The privacy page promised deletion by email, and there was no way to delete an account or its data (KG-13). Every user
has exactly one workspace (ADR015), and a personal workspace belongs to its one user: keeping an account without its
workspace, or the other way round, has no use.

Organizations were left out at first. Removing single members of an organization, or keeping their accounts, belongs
to user management (KG-71), not to deleting the organization.

## Options Considered
### Option 1 (SELECTED): Hard delete, external stores first, rows last
#### Consequences
* Adopted because: nothing personal stays behind, and a failure leaves a workspace that can be deleted again.
* Adopted despite: a failure after some files are gone leaves a workspace with documents whose files are missing, until
  the deletion is repeated.

### Option 2: Soft delete (mark the tenant deleted, clean up later)
#### Consequences
* Rejected because: every query would have to skip deleted tenants, and the data would stay longer than the user
  expects.
* Rejected despite: an accidental deletion could be undone.

### Option 3: Rows first, then embeddings and files
#### Consequences
* Rejected because: after the rows are gone nothing points to the leftovers, so a failure leaves them for good.

## Supporting Material
* [ADR010 – Keycloak sign-in and personal tenants](ADR010-keycloak-sign-in-and-personal-tenants.md)
* [ADR011 – One Postgres with three schemas](ADR011-one-postgres-with-three-schemas.md) (no cross-schema transaction)
* [ADR015 – Admins create workspaces and invite](ADR015-admins-create-workspaces-and-invite.md)
* [ADR017 – Permissions per role](ADR017-permissions-per-role.md)
* [ADR019 – Token usage table](ADR019-token-usage-table.md)
* Linear: KG-13 (Delete workspace), KG-51 (endpoints with cascades), KG-52 (remove the Keycloak users), KG-68 (leaving
  by joining another)
