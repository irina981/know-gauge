# ADR024 - Audit events, recorded by an aspect on the services
* Date: Dec 16, 2026
* Status: ACCEPTED
* Author: Irina Mijatovic

## Decision
Every change to a user or tenant leaves a row in `audit_events` (KG-78): who did what to which object, and what changed.

**The table** is generic, so other objects can use it later:
- `occurred_at`, `actor_user_id` (`0` = the system user), `action` (`CREATE`, `UPDATE`, `DELETE`), `object_type` (`USER`,
  `TENANT`), `object_id`.
- `tenant_id`: the tenant it happened in. A user may belong to another one later, so the user's row cannot say whose
  event it was.
- `details` (jsonb): only what changed, as `{"role": {"from": "TENANT_USER", "to": "TENANT_VIEWER"}}`; `null` for a
  deletion. Never content, tokens or secrets.
- No names or emails: users and tenants are soft deleted (ADR021), so their ids keep resolving. The log therefore shows
  the last known name, not the one at the time.
- Insert-only, without foreign keys. Deleting a workspace keeps its events.

**Recording**
- A custom aspect. A service method that changes an audited object is marked with the operation, `@Audited(UPDATE)`
  (`core.service.audit`), and **receives the object** as it is before the change. `AuditAspect` takes everything else from
  that object and knows no class: the objects implement `AuditedObject` (type, id, tenant, audited values).
- The old values are the object's before the call, the new ones those of the returned object, or of the received one when
  the method returns something else. An update without a difference writes nothing, nor does a method that returns
  `false`. A received collection gets an event per object (a deleted workspace's users).
- Audited values: a user's tenant, role, `ADMIN` and whether they are active (`User`); a tenant's type (`Tenant`); a tenant's
  own settings (`TenantSettings`, recorded as the tenant's).
- Events are written in the transaction of the change: both are saved or neither. The aspect runs inside the transaction
  advice (`TransactionConfig` sets the order). It throws without a transaction or without an `AuditedObject`.
- Spring AOP runs the aspect and sees only calls through a bean. The annotation is therefore on the short transactional
  services and on `UserWriter`, `TenantWriter` and `TenantSettingsWriter`, which take the object from services that work
  with ids.

| Change | Event |
|---|---|
| First sign-in | `CREATE USER`, and `CREATE TENANT` for a new personal one, by the system user |
| Role changed, `ADMIN` granted or revoked, deactivated, reactivated | `UPDATE USER` |
| Removed or left | `DELETE USER`; when the actor is the user, they left |
| Joins another workspace | `UPDATE USER` with `tenant` and `role`; a second one, only with `tenant`, in an organization they leave |
| Workspace created / deleted | `CREATE TENANT` / `DELETE TENANT`, and `DELETE USER` per member |
| Limits or configuration changed or reset | `UPDATE TENANT` with each setting's key |

- If the identity provider fails while a user is deactivated, the mark is taken back; both steps are in the log.
- Not recorded: invitations that nobody accepted (revoked ones are deleted for good, so the log would keep the email of
  someone who never joined), names and emails taken from Keycloak, preferences and system settings.

**Reading**: paged, newest first, filtered by time, actor, action, object type and object.
- `GET /api/admin/audit-events` (`ADMIN`): every tenant's events.
- `GET /api/tenant/audit-events` (`TENANT_ADMIN` of an organization): only its own. Changed limits are left out (only an `ADMIN`
  sets and sees them, ADR016). An actor from outside the organization is shown as "KnowGauge administrator", and another
  workspace a user came from or went to is not named. An `ADMIN` reads the same view of any workspace with `X-KG-Tenant`.
- The names come from native SQL, which still sees deleted users and tenants; they are marked as deleted.

**Retention**: `AuditCleanupJob` deletes events older than `kg.audit.retention` (default 12 months) once a day.

## Context
Who changed a role, removed a user or raised a limit was only in the application logs, which rotate. The emails about a
changed access (KG-79) are sent after the commit and can fail, so `AccessChangedEvent` is no base for a log that must be
complete.

## Options Considered
### Option 1 (SELECTED): A custom aspect and `@Audited` on service methods
#### Consequences
* Adopted because: the services only name the operation; the rest comes from the object, the same way everywhere, so
  another kind of object needs no new audit code.
* Adopted because: the annotation shows on the method that it is audited.
* Adopted despite: a new method that changes a user or tenant must be annotated, or it is not recorded.
* Adopted despite: the old values are those the service read. A user who joins a workspace in the seconds in which it is
  deleted is deleted without an event of their own.

### Option 2: The same aspect around the repositories
#### Consequences
* Rejected because: a repository does not know which operation a save is, and the audit would not show in the services.
* Rejected despite: a new service would be covered without an annotation.

### Option 3: Explicit calls to a recorder in each service
#### Consequences
* Rejected because: audit code in about eight services, each building its details by hand.
* Rejected despite: no aspect to know about.

### Option 4: AspectJ weaving instead of Spring AOP
#### Consequences
* Rejected because: another compiler step next to Lombok and MapStruct, or a Java agent at startup.
* Rejected despite: calls within the same class would be audited too.

### Option 5: Hibernate Envers
#### Consequences
* Rejected because: it copies whole rows into a table per entity and does not see the native updates that deactivate and
  delete users.

## Supporting Material
* [ADR014 – Settings per workspace](ADR014-settings-per-workspace.md)
* [ADR021 – Delete a personal workspace with its account](ADR021-delete-personal-workspace.md) (soft deletion)
* Linear: KG-78
