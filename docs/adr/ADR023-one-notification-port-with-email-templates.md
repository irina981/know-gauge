# ADR023 - One notification port, emails from templates
* Date: Dec 16, 2026
* Status: ACCEPTED
* Author: Irina Mijatovic

## Decision
Everything the app tells people outside the UI goes through one port, `NotificationSender` (KG-93). The core says who is
notified and of what; that it is an email, and how it is worded, belongs to the infra adapter.

**Core** (`core.port.notification`)
- `Notification`: a recipient and a `NotificationContent`, a sealed interface with one record per kind:
  `TestInvitationNotification`, `TenantInvitationNotification`, `AttemptResultNotification`, `AccessChangeNotification`. A
  record holds values, no wording.
- Who is notified, when, and what happens when sending fails (`NotificationDeliveryException`) stays with the service or
  notifier that sends: a failed invitation is stored on the invitation, a failed result or access change is logged.

**Infra** (`infra-mail-springmail`)
- `SpringMailNotificationSender` sends each notification as an email over SMTP.
- The texts are Mustache files, `src/main/resources/mailtemplates/*.txt`: `Subject: …` on the first line, an empty line, then
  the body, as plain text. Parts shared by several emails are in `partials/`. `EmailTemplateRenderer` chooses the file
  for each kind and fills it with the record's values.

**A new notification:** a record (added to `permits`), a template file with its line in `EmailTemplateRenderer.templateOf`
(it does not compile without), an example in `EmailTemplateRendererTest.everyEmail()` (the test fails without), and the place
that sends it.

Keycloak's emails (choosing a password, verifying an address) are not part of this: Keycloak sends them.

## Context
Every kind of email had its own port and Spring class, with the same sending and error handling and the text put together
in Java. A fifth kind would have been a fifth copy, and the ports named the channel: the core knew it was sending mail.

## Options Considered
### Option 1 (SELECTED): One port, a typed record per notification, Mustache templates in the adapter
#### Consequences
* Adopted because: a missing value or template is a compile error, and a test renders every template.
* Adopted because: another channel, or HTML emails, change only infra.
* Adopted because: Mustache sections handle optional parts (a personal message, a missing name) and keep logic out of the
  texts.
* Adopted despite: one more library (`jmustache`, its version managed by Spring Boot).
* Adopted despite: the recipient is still an email address, because that is all KnowGauge knows of participants and
  invitees.

### Option 2: A template ID and a map of parameters
#### Consequences
* Rejected because: a misspelled or missing parameter shows only when the notification is sent, and the core would name
  templates.
* Rejected despite: a new notification would need no new class.

### Option 3: The `{{var}}` replacement of the AI prompts
#### Consequences
* Rejected because: it has no optional parts, so each variation would need its own file or text put together in Java.

## Supporting Material
* [ADR009 – Public test links](ADR009-public-test-links.md), [ADR015 – Admins create workspaces and invite](ADR015-admins-create-workspaces-and-invite.md)
* Linear: KG-93, KG-79 (notifications about changed access)
