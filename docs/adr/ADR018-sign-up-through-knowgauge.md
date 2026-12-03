# ADR018 - Sign-up through KnowGauge, Keycloak closed except for signing in
* Date: Dec 3, 2026
* Status: ACCEPTED
* Author: Irina Mijatovic

## Decision
**Accounts are created on KnowGauge's own page** (`/sign-up`, from Create account, Try it for free and a workspace
invitation). Registration on Keycloak's pages is off.

1. The user enters first name, last name and email; **no password**. The UI calls `POST /api/public/sign-up`.
2. The backend creates the user in Keycloak through its admin API, over the internal network, and Keycloak emails an
   invitation with a link (24 hours).
3. The link confirms the email and lets the user choose the password, on Keycloak's page in our theme. It ends at
   `/sign-up/complete`, which offers to sign in.
4. The first sign-in creates the personal workspace, or joins the invited one, as before (ADR010, ADR015).

KnowGauge never sees a password. Until the link is opened the account cannot be used. Signing up again resends the email
while the address is unconfirmed, and does nothing once it is.

- Anyone may sign up. `kg.sign-up.invited-only=true` (`KG_SIGN_UP_INVITED_ONLY`) limits it to emails with an open
  workspace invitation.
- The answer is always `202` and the work runs in the background, so neither the answer nor its time tells whether an
  email is invited or has an account. Limits, in memory: 20 requests per client address and 3 emails per recipient an
  hour. Behind the proxies the address comes from `X-Forwarded-For` (`server.forward-headers-strategy=native`).
- Core has the port `IdentityProvider`; `knowgauge-service-infra-identity-keycloak` implements it with the confidential
  client `knowgauge-service`, whose service account has `manage-users` in the `knowgauge` realm only. Without its secret
  sign-up answers `503`.

**Keycloak is reachable from the internet only for signing in.** Caddy forwards `/realms/knowgauge` and `/resources` on
the `auth.` address and answers `404` to everything else: the admin console, the admin API and the `master` realm.

**The admin console opens only through an SSH tunnel** at `http://localhost:8180`, the only address the `master` realm
signs in at (`KC_HOSTNAME_ADMIN` and the realm's `frontendUrl`).

**The `master` realm is protected:** lockout after five wrong passwords, passwords of at least 14 characters, short
sessions, login and admin events kept for 30 days. The realm import cannot set these, so the one-shot compose service
`keycloak-setup` (`keycloak/setup-realms.sh`) does, on every `up`, together with the client above.

## Context
Caddy made all of Keycloak public, with its admin console protected by one password. Hiding Keycloak completely was
considered: it would move every password through KnowGauge.

## Options Considered
### Option 1 (SELECTED): Keycloak's sign-in page, our sign-up page, everything else internal
#### Consequences
* Adopted because: passwords only ever reach Keycloak; verification, reset and lockout stay its job.
* Adopted because: sign-up is in our design and under our rules (who may, how often).
* Adopted despite: the backend holds a secret that can manage (and reset) every user of the realm.
* Adopted despite: an unfinished sign-up leaves an unconfirmed user in Keycloak.

### Option 2: All forms in KnowGauge, Keycloak only backend to backend
#### Consequences
* Rejected because: it needs the password grant, which OAuth 2.1 drops, and every password would pass through KnowGauge.
* Rejected because: verification, reset, sessions and attack protection would have to be built again.

### Option 3: Keycloak's registration page
#### Consequences
* Rejected because: who may register and how often could not follow KnowGauge's rules (invitations).

## Supporting Material
* [ADR010 – Keycloak sign-in and personal tenants](ADR010-keycloak-sign-in-and-personal-tenants.md)
* [ADR012 – Roles are kept by KnowGauge](ADR012-roles-kept-by-knowgauge.md)
* [ADR015 – Admins create workspaces and invite people to them](ADR015-admins-create-workspaces-and-invite.md)
