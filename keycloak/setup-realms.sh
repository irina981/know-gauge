#!/bin/bash
# Settings the realm import cannot make, or that an already imported realm lacks (ADR018). Runs as the one-shot compose
# service keycloak-setup on every `docker compose up`, in both local-development/ and deploy/; running it again changes
# nothing. It signs in as Keycloak's bootstrap admin: once that account is removed or gets two-factor sign-in, the script
# stops with a message, and what it set before stays.
#
#   master     brute-force protection and a password policy for Keycloak's own admins; with KC_ADMIN_URL, the only address
#              they can sign in at (an SSH tunnel)
#   knowgauge  no registration on Keycloak's pages, the text of the sign-up email, and the client knowgauge-service the app
#              creates users with (its service account may manage the users of this realm, nothing else)
set -euo pipefail

: "${KC_BOOTSTRAP_ADMIN_USERNAME:?}" "${KC_BOOTSTRAP_ADMIN_PASSWORD:?}" "${KG_KEYCLOAK_CLIENT_SECRET:?}"
SERVER="${KC_SERVER:-http://keycloak:8080}"
CONFIG=/tmp/kcadm.config
kc() { /opt/keycloak/bin/kcadm.sh "$@" --config "$CONFIG"; }

sign_in() {
	KC_CLI_PASSWORD="$KC_BOOTSTRAP_ADMIN_PASSWORD" kc config credentials --server "$SERVER" --realm master \
		--user "$KC_BOOTSTRAP_ADMIN_USERNAME" 2>&1
}

for attempt in $(seq 1 60); do
	if output=$(sign_in); then break; fi
	# Never retry a refused password: that would count as an attack.
	if grep -qiE 'invalid_grant|invalid user|not fully set up|unauthorized' <<<"$output"; then
		echo "Keycloak refused the bootstrap admin; nothing changed. $output" >&2
		exit 1
	fi
	if [ "$attempt" = 60 ]; then
		echo "Keycloak did not answer: $output" >&2
		exit 1
	fi
	sleep 3
done

# Five wrong passwords lock the account for a minute, then longer, up to 15 minutes.
kc update realms/master \
	-s bruteForceProtected=true -s permanentLockout=false -s failureFactor=5 \
	-s waitIncrementSeconds=60 -s maxFailureWaitSeconds=900 -s maxDeltaTimeSeconds=43200 \
	-s 'passwordPolicy="length(14) and notUsername and notEmail"' \
	-s registrationAllowed=false -s resetPasswordAllowed=false -s rememberMe=false \
	-s ssoSessionIdleTimeout=1800 -s ssoSessionMaxLifespan=14400 \
	-s eventsEnabled=true -s eventsExpiration=2592000 -s adminEventsEnabled=true
if [ -n "${KC_ADMIN_URL:-}" ]; then
	kc update realms/master -s "attributes.frontendUrl=$KC_ADMIN_URL"
	# The tokens' issuer changed with it.
	sign_in >/dev/null
fi

kc update realms/knowgauge -s registrationAllowed=false
kc create realms/knowgauge/localization/en -f - <<'JSON'
{
  "executeActionsSubject": "Your invitation to KnowGauge",
  "executeActionsBody": "Hello,\n\nyou are invited to KnowGauge. To finish creating your KnowGauge account, confirm your email address and choose your password here:\n\n{0}\n\nThe link works for {4}. If you did not ask for an account, ignore this email.\n",
  "executeActionsBodyHtml": "<p>Hello,</p><p>you are invited to KnowGauge. To finish creating your account, confirm your email address and choose your password:</p><p><a href=\"{0}\">Finish setting up your account</a></p><p>The link works for {4}. If you did not ask for an account, ignore this email.</p>"
}
JSON

CLIENT=$(kc get clients -r knowgauge -q clientId=knowgauge-service --fields id --format csv --noquotes)
if [ -z "$CLIENT" ]; then
	CLIENT=$(kc create clients -r knowgauge -i -s clientId=knowgauge-service -s 'name=KnowGauge backend')
fi
# The secret goes through stdin, not the command line.
kc update "clients/$CLIENT" -r knowgauge -m -f - <<JSON
{
  "enabled": true, "publicClient": false, "clientAuthenticatorType": "client-secret",
  "secret": "$KG_KEYCLOAK_CLIENT_SECRET", "serviceAccountsEnabled": true,
  "standardFlowEnabled": false, "implicitFlowEnabled": false, "directAccessGrantsEnabled": false
}
JSON
kc add-roles -r knowgauge --uusername service-account-knowgauge-service \
	--cclientid realm-management --rolename manage-users

# Keycloak's admin API only takes tokens with this scope; only this client gets it.
SCOPE=$(kc get client-scopes -r knowgauge --fields id,name --format csv --noquotes | grep ',kc-admin-api$' | cut -d, -f1)
kc update "clients/$CLIENT/default-client-scopes/$SCOPE" -r knowgauge -n

echo "Keycloak realms are set up."
