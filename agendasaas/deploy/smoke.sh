#!/usr/bin/env bash
# Checks a running AgendaSaaS stack from the outside. Exit code 0 only if every check passes.
# Every check must be able to fail when the stack is down: a check that passes on nothing proves nothing.
# Usage: agendasaas/deploy/smoke.sh        (reads agendasaas/deploy/.env)
set -uo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# Like Compose, a variable already in the environment wins over the file: `DEMO_DATA=true deploy/smoke.sh`.
preset_demo="${DEMO_DATA:-}"
set -a
# shellcheck disable=SC1091
[ -f "$here/.env" ] && . "$here/.env"
set +a
[ -z "$preset_demo" ] || DEMO_DATA="$preset_demo"
API="http://127.0.0.1:${API_PORT:-8100}"
WEB="http://127.0.0.1:${WEB_PORT:-8101}"
compose() { docker compose -f "$here/compose.yaml" "$@"; }
failed=0

check() { # name, function, args...
  local name="$1"; shift
  if "$@" > /dev/null 2>&1; then printf 'PASS  %s\n' "$name"; else printf 'FAIL  %s\n' "$name"; failed=$((failed + 1)); fi
}
http_status() { curl -s -o /dev/null -w '%{http_code}' --max-time 10 "$@"; }
status_is() { [ "$(http_status "${@:2}")" = "$1" ]; } # code, curl args...
body_has() { curl -s --max-time 10 "$2" | grep -q "$1"; } # text, url
auth_status() { # user, password -> HTTP status of the login request
  http_status -X POST "$WEB/api/authenticate" -H 'Content-Type: application/json' -d "{\"username\":\"$1\",\"password\":\"$2\"}"
}
login() { # user, password -> token on stdout (empty on failure)
  curl -s --max-time 10 -X POST "$WEB/api/authenticate" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | sed -n 's/.*"id_token":"\([^"]*\)".*/\1/p'
}
# Rejected means: the API answered with an error status (4xx or 5xx) and no token came back. "Nobody answered" (000) is not a rejection.
rejects() { local s; s="$(auth_status "$1" "$2")"; [ "$s" -ge 400 ] 2> /dev/null && [ "$s" -lt 600 ] && [ -z "$(login "$1" "$2")" ]; }
accepts() { [ -n "$(login "$1" "$2")" ]; }
runs_as_non_root() { # service
  local uid; uid="$(compose exec -T "$1" id -u 2> /dev/null | tr -d '\r\n')"
  [[ "$uid" =~ ^[0-9]+$ ]] && [ "$uid" != 0 ]
}
database_is_private() {
  # Reads the container's own port bindings: the output format of "compose port" differs between Compose versions.
  local id; id="$(compose ps -q db 2> /dev/null)"
  [ -n "$id" ] && [ "$(docker inspect --format '{{.State.Running}}' "$id" 2> /dev/null)" = true ] \
    && [ -z "$(docker inspect --format '{{range $p, $b := .NetworkSettings.Ports}}{{range $b}}{{.HostPort}}{{end}}{{end}}' "$id" 2> /dev/null)" ]
}
get_status() { http_status -H "Authorization: Bearer $1" "$WEB$2"; } # token, path
json() { python3 -c "import sys,json; d=json.load(sys.stdin); print($1)"; } # python expression over d
# What a customer does in the app, through the production images: sign up, book a free slot, the same slot is taken (409),
# cancel it, and it shows as cancelled. Needs DEMO_DATA (the company barberia-norte must exist).
customer_books_and_cancels() { # token
  TOKEN="$1" WEB="$WEB" python3 - <<'PY'
import json, os, sys, urllib.request, urllib.error
from datetime import date, timedelta
web, token = os.environ["WEB"], os.environ["TOKEN"]
def call(method, path, body=None):
    req = urllib.request.Request(web + path, method=method, data=json.dumps(body).encode() if body is not None else None,
                                 headers={"Content-Type": "application/json", "Authorization": "Bearer " + token})
    try:
        with urllib.request.urlopen(req, timeout=15) as r:
            raw = r.read()
            return r.status, json.loads(raw) if raw else None
    except urllib.error.HTTPError as e:
        return e.code, None
_, catalog = call("GET", "/api/me/catalog")
service, professional = catalog["services"][0]["id"], catalog["professionals"][0]["id"]
for offset in range(1, 8):
    _, slots = call("GET", f"/api/me/availability?serviceId={service}&professionalId={professional}&date={date.today() + timedelta(days=offset)}")
    if slots:
        break
else:
    sys.exit("no free slot in the next 7 days")
request = {"professionalId": professional, "serviceId": service, "startAt": slots[0]}
status, booking = call("POST", "/api/me/bookings", request)
if status != 201: sys.exit(f"book: {status}")
if call("POST", "/api/me/bookings", request)[0] != 409: sys.exit("the same slot was not refused")
if call("POST", f"/api/me/bookings/{booking['id']}/cancel")[0] != 200: sys.exit("cancel failed")
_, mine = call("GET", "/api/me/bookings")
if [b["status"] for b in mine if b["id"] == booking["id"]] != ["CANCELLED"]: sys.exit("not cancelled")
PY
}

check "web serves the Angular app"                  body_has '<app-root' "$WEB/"
check "web falls back to index.html on a deep link" body_has '<app-root' "$WEB/agenda"
check "api health is UP"                            body_has '"status":"UP"' "$API/management/health"
check "api answers through the web proxy"           status_is 401 "$WEB/api/account"
check "default admin/admin is rejected"             rejects admin admin
check "default user/user is rejected"               rejects user user
check "admin logs in with ADMIN_PASSWORD"           accepts admin "${ADMIN_PASSWORD:-missing}"
check "the database is not published to the host"   database_is_private
check "api runs as a non-root user"                 runs_as_non_root api
check "web runs as a non-root user"                 runs_as_non_root web

if [ "${DEMO_DATA:-false}" = "true" ]; then
  owner_norte="$(login dueno-norte "${DEMO_PASSWORD:-missing}")"
  owner_sur="$(login dueno-sur "${DEMO_PASSWORD:-missing}")"
  customer="$(login cliente-norte "${DEMO_PASSWORD:-missing}")"
  check "the public page of a company needs no login"      body_has 'Barbería Norte' "$WEB/api/public/companies/barberia-norte"
  check "an unknown company code is a 404"                 status_is 404 "$WEB/api/public/companies/no-existe"
  check "the owner of Barbería Norte logs in"              test -n "$owner_norte"
  check "Barbería Norte sees its own branches"             test "$(curl -s --max-time 10 -H "Authorization: Bearer $owner_norte" "$WEB/api/branches" | grep -c 'Palermo')" -ge 1
  check "Estética Sur does not see them (isolation)"       test "$(curl -s --max-time 10 -H "Authorization: Bearer $owner_sur" "$WEB/api/branches" | grep -c 'Palermo')" -eq 0
  check "a customer logs in"                               test -n "$customer"
  check "a customer cannot read the company's customers"   test "$(get_status "$customer" /api/customers)" = 403
  check "a customer books, is refused twice, and cancels"  customer_books_and_cancels "$customer"
fi

echo
if [ "$failed" -eq 0 ]; then echo "All checks passed."; else echo "$failed check(s) failed."; fi
exit "$failed"
