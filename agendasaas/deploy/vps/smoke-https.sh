#!/usr/bin/env bash
# Checks a deployed server from the outside, over HTTPS. Exit code 0 only if every check passes.
# Every check must be able to fail when nothing is deployed: a check that passes on nothing proves nothing.
#
# Usage: DOMAIN=app.example.com ADMIN_PASSWORD=... agendasaas/deploy/vps/smoke-https.sh
# Optional:
#   CURL_OPTS    extra curl options, e.g. "--resolve app.example.com:443:127.0.0.1 --cacert ca.crt" (simulation)
#   SSH_TARGET   user@host, to also check the server itself (published ports, secrets file mode)
#   SSH_OPTS     extra ssh options
#   DEMO_DATA    true when the server was deployed with demo data: adds the checks that need it
set -uo pipefail
: "${DOMAIN:?set DOMAIN to the site name, for example app.example.com}"
# shellcheck disable=SC2206 # word splitting of the option lists is intended
curl_opts=(${CURL_OPTS:-})
# shellcheck disable=SC2206
ssh_opts=(${SSH_OPTS:-})
URL="https://$DOMAIN"
failed=0

check() { # name, function, args...
  local name="$1"; shift
  if "$@" > /dev/null 2>&1; then printf 'PASS  %s\n' "$name"; else printf 'FAIL  %s\n' "$name"; failed=$((failed + 1)); fi
}
c() { curl -s --max-time 15 "${curl_opts[@]}" "$@"; }
body_has() { c "$2" | grep -q "$1"; } # text, url
status_is() { [ "$(c -o /dev/null -w '%{http_code}' "${@:2}")" = "$1" ]; } # code, curl args...
header_has() { c -D - -o /dev/null "$2" | grep -qi "^$1"; } # header name, url
login() { # user, password -> token on stdout (empty on failure)
  c -X POST "$URL/api/authenticate" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | sed -n 's/.*"id_token":"\([^"]*\)".*/\1/p'
}
rejects_login() { local s; s="$(c -o /dev/null -w '%{http_code}' -X POST "$URL/api/authenticate" -H 'Content-Type: application/json' -d "{\"username\":\"$1\",\"password\":\"$2\"}")"; [ "$s" -ge 400 ] 2> /dev/null && [ "$s" -lt 600 ] && [ -z "$(login "$1" "$2")" ]; }
accepts_login() { [ -n "$(login "$1" "$2")" ]; }
redirects_to_https() { # the plain-HTTP port must answer with a redirect to https, never with content
  local out; out="$(c -o /dev/null -w '%{http_code} %{redirect_url}' "http://$DOMAIN/")"
  [[ "$out" =~ ^30[1278]\ https:// ]]
}
remote() { ssh "${ssh_opts[@]}" "$SSH_TARGET" "$@"; }
only_caddy_publishes_ports() { # no container but caddy may publish a port on the host
  local published; published="$(remote "docker ps --format '{{.Names}} {{.Ports}}'")" || return 1
  [ -n "$published" ] && ! printf '%s\n' "$published" | grep -v '^agendasaas-deploy-caddy' | grep -q '0\.0\.0\.0:\|\[::\]:\|127\.0\.0\.1:'
}
secrets_file_is_private() { [ "$(remote "stat -c %a agendasaas/deploy/.env")" = 600 ]; }

check "https serves the Angular app with a trusted certificate" body_has '<app-root' "$URL/"
check "https falls back to index.html on a deep link"           body_has '<app-root' "$URL/agenda"
check "plain http redirects to https"                           redirects_to_https
check "Strict-Transport-Security is sent"                       header_has 'strict-transport-security' "$URL/"
check "the API answers through the proxy (401 without a token)" status_is 401 "$URL/api/account"
check "default admin/admin is rejected"                         rejects_login admin admin
check "admin logs in with the generated password"               accepts_login admin "${ADMIN_PASSWORD:-missing}"
if [ "${DEMO_DATA:-false}" = "true" ]; then
  check "the public page of a company needs no login"           body_has 'Barbería Norte' "$URL/api/public/companies/barberia-norte"
fi
if [ -n "${SSH_TARGET:-}" ]; then
  check "only caddy publishes ports on the server"              only_caddy_publishes_ports
  check "the secrets file on the server has mode 600"           secrets_file_is_private
fi

echo
if [ "$failed" -eq 0 ]; then echo "All checks passed."; else echo "$failed check(s) failed."; exit 1; fi
