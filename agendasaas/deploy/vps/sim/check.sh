#!/usr/bin/env bash
# Runs smoke-https.sh against the simulated server. The admin password is read from the server into this
# process only: it is never printed and never written to a file here.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"

# Caddy's local CA signs the certificate; trust exactly that CA for this run, not the system store.
ca="$SIM_STATE/caddy-root.crt"
sim_ssh deploy 'docker exec agendasaas-deploy-caddy-1 cat /data/caddy/pki/authorities/local/root.crt' > "$ca"

DEMO_DATA="${DEMO_DATA:-true}" \
ADMIN_PASSWORD="$(sim_ssh deploy 'grep "^ADMIN_PASSWORD=" agendasaas/deploy/.env | cut -d= -f2-')" \
DOMAIN="$SIM_DOMAIN" \
CURL_OPTS="--cacert $ca --resolve $SIM_DOMAIN:443:127.0.0.1 --resolve $SIM_DOMAIN:80:127.0.0.1" \
SSH_TARGET=deploy@127.0.0.1 SSH_OPTS="$SIM_SSH_OPTS" \
  bash "$here/../smoke-https.sh"
