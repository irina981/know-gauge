# Deployment (single server, Docker Compose)

This folder runs KnowGauge on one server with the `prod` Spring profile. For development on your machine, use
[`local-development/`](../local-development/README.md) instead.

| File | Purpose |
|---|---|
| `docker-compose.yml` | Caddy (HTTPS), the app, one Postgres, Keycloak, MinIO, the web UI and the Dozzle log viewer |
| `caddy/Caddyfile` | The two public addresses and what they lead to. They come from `.env` |
| `../keycloak/knowgauge-realm.json` | The `knowgauge` realm template, shared with `local-development/`: email verification, password policy, SMTP and the UI client. Imported on the first start, with its `${VAR:default}` placeholders filled from the keycloak service's environment |
| `../keycloak/setup-realms.sh` | What the realm import cannot set (ADR018): protection of the `master` realm, the sign-up email and the client the app creates users with. Run by `keycloak-setup` on every `up` |
| `keycloak/knowgauge-users-0.json` | The first admin's sign-in (`KG_ADMIN_EMAIL`, `KG_ADMIN_PASSWORD`, changed at the first sign-in), imported with the realm. No demo users, no roles. The app makes `KG_ADMIN_EMAIL` an `ADMIN` at sign-in (ADR012) |
| `.env.example` | Every variable `docker-compose.yml` reads, with the required secrets first |
| `.env` | Your copy of `.env.example` with real values (gitignored, never commit it) |
| `dozzle/users.yml` | Dozzle login (gitignored, created in step 3) |

## What runs

| Service | Image | Published | What it is for |
|---|---|---|---|
| `caddy` | `caddy:2-alpine` | 80, 443 | HTTPS for the UI (`KG_PUBLIC_UI_URL`) and Keycloak (`KG_AUTH_URL`), with certificates it gets and renews by itself |
| `knowgauge-ui` | built from `know-gauge-ui` | – | The web UI. Forwards `/api` to the app |
| `knowgauge-service` | built from the root `Dockerfile` | – | The Spring Boot app, `prod` profile, JSON logs |
| `postgres` | `pgvector/pgvector:pg15` | – | One database (`knowgauge`) with three schemas (ADR011): `knowgauge` (app data), `vectors` (embeddings) and `keycloak` (Keycloak, its own login). [`../postgres/initdb`](../postgres/initdb/01-schemas.sh) creates them on the first start |
| `keycloak-setup` | same as `keycloak` | – | One-shot: runs `setup-realms.sh`, then exits |
| `keycloak` | `quay.io/keycloak/keycloak:26.8.2` | `127.0.0.1:8180` | Sign-in (ADR010), production mode, reached through Caddy at `KG_AUTH_URL`. Loads the login theme from the `know-gauge-ui` clone |
| `minio` | `cgr.dev/chainguard/minio:latest` | – | Object storage for the uploaded PDFs. The app creates the bucket at startup |
| `dozzle` | `amir20/dozzle:latest` | `127.0.0.1:8888` | Log viewer, behind a login |

Only Caddy is reachable from the network; Keycloak and Dozzle listen on `127.0.0.1`. Every container restarts
automatically and keeps at most 3 × 20 MB of Docker logs. Data lives in the named volumes `knowgauge_db_data`
(all three schemas) and `knowgauge_minio_data`, and the certificates in `knowgauge_caddy_data`, so it survives `docker compose down` (but not `down -v`).

## First-time setup

The server needs Docker with the Compose plugin, about 4 GB of RAM, and ports 80 and 443 free and open in the firewall.

Before the first start, create DNS `A` (and `AAAA`) records for both public addresses, for example `app.` and `auth.`,
pointing at the server. Caddy needs them to get the certificates. **On Cloudflare, set them to "DNS only"** (grey
cloud): its proxy ends requests after about 100 seconds, and test generation can take longer.

1. Clone both repositories side by side:

   ```bash
   git clone https://github.com/irina981/know-gauge.git
   git clone https://github.com/irina981/know-gauge-ui.git
   cd know-gauge/deploy
   ```

   If the UI is elsewhere, set `KG_UI_SOURCE` in `.env`.

2. Create `.env` and fill in the required values: the secrets, the public UI and Keycloak addresses
   (`KG_PUBLIC_UI_URL`, `KG_AUTH_URL`) and the first admin (`KG_ADMIN_EMAIL`, `KG_ADMIN_PASSWORD`, temporary):

   ```bash
   cp .env.example .env
   ```

   Build the Keycloak login theme in the UI clone (needs Node 20 and Maven):

   ```bash
   cd ../../know-gauge-ui && npm ci && npm run build-keycloak-theme && cd -
   ```

3. Create the Dozzle login. This writes a bcrypt hash, not the password:

   ```bash
   docker run --rm amir20/dozzle generate admin --password 'choose-a-password' --name Admin > dozzle/users.yml
   ```

4. Build and start everything:

   ```bash
   docker compose up -d --build
   docker compose ps
   ```

   The first build downloads the Maven and npm dependencies and takes a few minutes. The UI starts once the app's
   healthcheck reports `UP`. Flyway creates the app's tables on the first start, and Keycloak imports the realm.
   The `prod` profile seeds no topics or documents. Sign in at the UI with `KG_ADMIN_EMAIL`; Keycloak asks for a new
   password.

## Logs

The app logs one JSON object per line in the Elastic Common Schema (ECS) format
(`logging.structured.format.console` in `application-prod.properties`). Lines written during ingestion carry a
`documentId` field and lines written during test generation a `testId` field.

Dozzle shows the logs of all containers, with live tail, search, level filters and JSON lines as fields. It reads
the Docker socket, which gives full control of the server, so it only listens on `127.0.0.1`. To open it from your
computer, use an SSH tunnel:

```bash
ssh -L 8888:localhost:8888 user@your-server
```

Then browse to http://localhost:8888 and sign in with the user from step 3.

Dozzle stores no logs. It shows what Docker keeps: up to 60 MB per container, and nothing from a container that
was removed (`docker compose up` after a rebuild recreates the container). For longer history, dashboards or
alerts, add Grafana Loki with Grafana Alloy; the JSON format stays the same.

## HTTPS

Caddy redirects HTTP to HTTPS. If an address does not answer, `docker compose logs caddy` says why a certificate could
not be issued (usually DNS or a closed port 80). To apply a changed `Caddyfile`:

```bash
docker compose exec caddy caddy reload --config /etc/caddy/Caddyfile
```

A changed address in `.env` needs `docker compose up -d`. The realm keeps the UI address it was first imported with,
so change it in Keycloak's client `knowgauge-ui` too.

## Keycloak admin console

From the internet only the sign-in pages are reachable (`/realms/knowgauge`, `/resources`); everything else answers 404.
The admin console opens through an SSH tunnel, on this exact port:

```bash
ssh -L 8180:localhost:8180 user@your-server
```

Then browse to http://localhost:8180/admin and sign in with `KC_BOOTSTRAP_ADMIN_USERNAME` and its password. After the
first sign-in, create your own admin in the `master` realm (role `admin`), set up two-factor sign-in for it (Account
console → Signing in) and delete the bootstrap admin. From then on `keycloak-setup` stops with "refused the bootstrap
admin": what it set stays, but a later change of `setup-realms.sh` or `KG_KEYCLOAK_CLIENT_SECRET` must be made in the
console. `docker compose logs keycloak-setup` shows its last run.

Five wrong passwords lock an admin out for a minute, then longer, up to 15 minutes.

## Updating

```bash
cd know-gauge && git pull && cd ../know-gauge-ui && git pull && cd ../know-gauge/deploy
docker compose up -d --build
```

## Not covered yet

- **Backups.** One `pg_dump` of the `knowgauge` database covers the app data, the embeddings and Keycloak. Back up
  the MinIO volume too.
