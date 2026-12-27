# Local development

This folder holds the Docker Compose setup for running KnowGauge on your machine. It contains:

| File | Purpose |
|---|---|
| `docker-compose.yml` | The backing services and the containerised app |
| `.env.example` | Optional overrides for the variables `docker-compose.yml` reads |
| `.env` | Optional local copy of `.env.example` (gitignored, never commit it) |

## Setup

This setup is for local development only, so no `.env` file is required. Every variable in `docker-compose.yml`
has a default that matches `application-local.properties`:

| Variable | Default |
|---|---|
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `knowgauge` / `knowgauge_user` / `knowgauge_pass` |
| `KEYCLOAK_DB_USER` / `KEYCLOAK_DB_PASSWORD` | `keycloak_user` / `keycloak_pass` (Keycloak's login, limited to the `keycloak` schema) |
| `MINIO_ROOT_USER` / `MINIO_ROOT_PASSWORD` | `minio` / `minio12345` |
| `OPENAI_API_KEY` | none (needed for ingestion and test generation) |
| `KG_TESTGEN_VERIFICATION_PROVIDER` | `openai` (set `ollama`, with `--profile ollama`, to verify locally) |
| `KG_OLLAMA_MODEL` | `qwen2.5:7b-instruct` (opt-in local model for distractor verification) |

The only value you need to supply is `OPENAI_API_KEY`, and only when running the app in a container. Set it in your
shell, or copy `.env.example` to `.env` and put it there. Compose reads `.env` from this folder (if it exists) for
`${...}` substitution, and shell variables take precedence. If you change a default, change
`application-local.properties` too, otherwise the app run from the IDE can't connect.

## What gets started

All containers join the `knowgauge-network` bridge network. The databases and the app have healthchecks, and data is kept in
named volumes, so it survives `docker compose down` (use `down -v` to wipe it).

Before ADR011 there were two Postgres containers and Keycloak kept a file database. Their volumes
(`postgres_data`, `postgres_vectors_data`, `keycloak_data`) are no longer used: the new `db_data` volume starts empty
and the dev seed fills it again. Remove the old ones with
`docker volume rm local-development_postgres_data local-development_postgres_vectors_data local-development_keycloak_data`.

| Service | Container | Image | Host ports | Volume | What it is for |
|---|---|---|---|---|---|
| `postgres` | `knowgauge-postgres` | `pgvector/pgvector:pg15` | 5432 | `db_data` | The one database (`knowgauge`, ADR011), with three schemas: `knowgauge` (topics, documents, chunks, tests, attempts, users; Flyway on app startup), `vectors` (chunk embeddings, `vector(1536)`) and `keycloak` (Keycloak, its own login). [`../postgres/initdb`](../postgres/initdb/01-schemas.sh) creates the schemas and Keycloak's login when the volume is first created |
| `minio` | `knowgauge-minio` | `cgr.dev/chainguard/minio:latest` | 9000 (S3 API), 9001 (web console) | `minio_data` | Object storage for the uploaded PDF files |
| `keycloak` | `knowgauge-keycloak` | `quay.io/keycloak/keycloak:26.8.2` | 8180 → 8080 (localhost only) | – (schema `keycloak`) | Sign-in (ADR010), used when the app runs with `KG_SECURITY_MODE=oidc`. Starts after `postgres` is healthy. Imports the `knowgauge` realm on first start from `../keycloak/knowgauge-realm.json` (the template shared with `deploy/`, placeholders filled from the compose environment) and the users from `keycloak/knowgauge-users-0.json`, and loads the login theme from `../../know-gauge-ui/dist_keycloak` (see [Sign-in](#sign-in-keycloak)) |
| `keycloak-setup` | `knowgauge-keycloak-setup` | same as `keycloak` | – | – | One-shot: runs `../keycloak/setup-realms.sh` (ADR018: `master` realm protection, the client the app creates users with), then exits |
| `dozzle` | `knowgauge-dozzle` | `amir20/dozzle:latest` | 8888 → 8080 (localhost only) | – | Web log viewer for all containers on this Docker host (see [Logs](#logs)) |
| `ollama` | `knowgauge-ollama` | `ollama/ollama:latest` | 11434 | `ollama_data` | Opt-in (`--profile ollama`). Local LLM server for the optional local distractor verifier |
| `ollama-pull` | `knowgauge-ollama-pull` | `ollama/ollama:latest` | – | – | Opt-in (`--profile ollama`). One-shot: pulls `KG_OLLAMA_MODEL` into `ollama_data`, then exits. The first pull downloads about 4.7 GB |
| `knowgauge-service` | `knowgauge-service` | built from the root `Dockerfile` | 8080 (HTTP), 5005 (JDWP debugger) | – | The Spring Boot app, run with the `local` profile (hostnames overridden through env vars). Only in the `full` compose profile (see option 2). Starts only after the other services are healthy |

The database and MinIO credentials come from `POSTGRES_*`, `KEYCLOAK_DB_*` and `MINIO_ROOT_*` (defaults
above). The app also needs `OPENAI_API_KEY` for embeddings and test generation.

With the `local` profile the app seeds a fixed topic tree, creates the MinIO bucket and uploads the sample PDFs from
`knowgauge-service-rest-api/src/main/resources/devdocs/` at startup. `ScheduledIngestionJob` then ingests them in the
background, a batch every few minutes (`kg.ingestion.job.*`), so on a new database it takes a while until every document is
`INGESTED`. What the sample documents contain and how their PDFs are built is described in
[`demo-content/`](../demo-content/README.md).

## Option 1: backing services only (run the app from the IDE)

This is the usual setup while coding. Start the databases and MinIO in Docker, then run the app locally with the
`local` profile, which points at `localhost:5432` (schemas `knowgauge` and `vectors`) and `localhost:9000`.

A plain `up` starts only these backing services and Dozzle. The app sits in the `full` compose profile and Ollama in the
`ollama` compose profile. From the repository root:

```bash
docker compose -f local-development/docker-compose.yml up -d
```

Distractor verification uses OpenAI `gpt-6.1-sol`. To try the local Ollama verifier instead (it judged distractors
unreliably, see [ADR003](../docs/adr/ADR003-grounded-reason-first-verification.md)), add `--profile ollama` and set
`kg.testgen.verification.provider=ollama`. If Ollama already runs natively on port 11434, run
`ollama pull qwen2.5:7b-instruct` once instead.

```bash
mvn -pl knowgauge-service-rest-api spring-boot:run -Dspring-boot.run.profiles=local
```

The `local` profile has the local database and MinIO credentials built in, but `OPENAI_API_KEY` must be set in your
environment. The VS Code launch configuration loads it from `local-development/.env`.

## Option 2: everything in containers

From the repository root:

Enable the `full` profile to also build and start the app container:

```bash
docker compose -f local-development/docker-compose.yml --profile full up --build
```

Compose builds the app image with the repository root as the build context. The service is ready once its
healthcheck (`/actuator/health/readiness`) reports `UP`. To debug, attach a remote debugger to port 5005.

## Sign-in (Keycloak)

By default the app runs in security mode `fixed`: no sign-in, every request runs as tenant 1 (the sample library,
"KnowGauge Samples") and user 1. To sign in through Keycloak (ADR010):

1. Set `KG_SECURITY_MODE=oidc` in `.env` (app container) or in the IDE run configuration.
2. In know-gauge-ui, set `VITE_OIDC_AUTHORITY=http://localhost:8180/realms/knowgauge` in `.env.local` and restart
   `npm run dev`. The UI then opens on its home page with **Sign in** / **Create account**.
3. Optional, for the KnowGauge-styled login pages: in know-gauge-ui run `npm run build-keycloak-theme`, then
   start (or restart) keycloak. Stop keycloak first when rebuilding: on Windows the mounted jar is locked. Without the
   theme Keycloak shows its own pages.

The realm import creates these users (change the admin with `KG_ADMIN_EMAIL` / `KG_ADMIN_PASSWORD` before the first
start). Passwords need at least 8 characters and may not equal the email (realm password policy). Every user gets a
personal tenant on their first sign-in.

New users create an account in the UI (ADR018): **Create account** or **Try it for free** → name and email → the
backend creates the Keycloak user → Keycloak emails a link (open it in Mailpit, http://localhost:8025) → choose a
password → sign in. The one-shot service `keycloak-setup` prepares an existing realm for this on every `up`.

| User | Password | Roles |
|---|---|---|
| `admin@knowgauge.local` (`KG_ADMIN_EMAIL`) | `admin-pass` (`KG_ADMIN_PASSWORD`) | `ADMIN` (granted by the app at sign-in, `kg.account.admin-emails`) + `TENANT_ADMIN` of their own tenant |
| `alice@knowgauge.local` | `alice-pass` | `TENANT_ADMIN` of their own tenant |
| `olivia@brightline.local` | `olivia-pass` | `TENANT_ADMIN` of the seeded organization **Brightline Logistics** (`R__dev_workspaces.sql`) |
| `uma@brightline.local` | `uma-pass` | `TENANT_USER` of Brightline Logistics |
| `victor@brightline.local` | `victor-pass` | `TENANT_VIEWER` of Brightline Logistics |
| `petra@knowgauge.local` | `petra-pass` | `TENANT_ADMIN` of a personal workspace with topics and documents |
| `nina@knowgauge.local` | `nina-pass` | `TENANT_ADMIN` of a second personal workspace with topics and documents |

The Keycloak admin console (http://localhost:8180, master realm) has its own login: `KC_BOOTSTRAP_ADMIN_USERNAME` /
`KC_BOOTSTRAP_ADMIN_PASSWORD`, `admin` / `admin` by default. The realm is imported only when it doesn't exist yet:
after changing `knowgauge-realm.json` or `knowgauge-users-0.json`, change the setting in the console, or delete the `db_data` volume (this resets
the app's data too).

To call the API without the UI, get a token for a local user and send it as `Authorization: Bearer …` (or paste it
into Swagger UI's **Authorize**):

```bash
curl -s -d grant_type=password -d client_id=knowgauge-ui -d username=alice@knowgauge.local -d password=alice-pass http://localhost:8180/realms/knowgauge/protocol/openid-connect/token
```

## Useful URLs

| What | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| Health | http://localhost:8080/actuator/health |
| Logs (Dozzle) | http://localhost:8888 |
| Keycloak (admin console, account pages) | http://localhost:8180 |
| Mail (Mailpit) | http://localhost:8025 |
| MinIO console | http://localhost:9001 (log in with `MINIO_ROOT_USER` / `MINIO_ROOT_PASSWORD`) |

## Logs

Dozzle shows the logs of every container on your Docker host at **http://localhost:8888**: live tail, search
(plain text or regex), level filters, several containers side by side, and download. It reads the Docker socket
and stores nothing, so it shows what Docker still keeps for each container. It has no login and listens on
`localhost` only.

The app run from the IDE logs to your IDE console, not to Docker, so Dozzle only shows it when the app runs in a
container (option 2). The `local` profile logs plain text. To see the JSON format used in production, uncomment
`LOGGING_STRUCTURED_FORMAT_CONSOLE: ecs` under `knowgauge-service` in `docker-compose.yml`: Dozzle then shows each
line as fields, including `documentId` during ingestion and `testId` during test generation.

To log every SQL statement, set `logging.level.org.hibernate.SQL=DEBUG` in `application-local.properties`, rebuild the app and
search for `org.hibernate.SQL`. The values show as `?`. For a test with "Avoid repeats", the line `Avoid repeats: … used
chunks` lists the ids of the used chunks, also without the SQL log.

## Common commands

You can also run these from inside this folder and drop the `-f` flag.

```bash
docker compose -f local-development/docker-compose.yml ps
```

```bash
docker compose -f local-development/docker-compose.yml logs -f knowgauge-service
```

```bash
docker compose -f local-development/docker-compose.yml --profile full down
```

```bash
docker compose -f local-development/docker-compose.yml --profile full down -v
```

Pass `--profile full` to `down` so it also removes the app container (add `--profile ollama` if you started Ollama). The last command also deletes the volumes, so the databases and stored files start empty next time.
