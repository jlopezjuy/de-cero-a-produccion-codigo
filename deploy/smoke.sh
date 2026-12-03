#!/usr/bin/env bash
# Checks a running stack (docker compose up) from the outside. Exit code 0 only if every check passes.
# Every check must be able to fail when the stack is down: a check that passes on nothing proves nothing.
# Usage: deploy/smoke.sh        (reads deploy/.env)
set -uo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
set -a
# shellcheck disable=SC1091
[ -f "$here/.env" ] && . "$here/.env"
set +a
API="http://127.0.0.1:${API_PORT:-8080}"
WEB="http://127.0.0.1:${WEB_PORT:-8081}"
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
# A deactivated account answers 500 in the generated code ("User user was not activated"); see the chapter notes.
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
authorized_body_has() { # token, text, path
  curl -s --max-time 10 -H "Authorization: Bearer $1" "$WEB$3" | grep -q "$2"
}
every_specialty_has_a_dentist() { # patient token -> what the mobile app needs to book
  local ids id
  ids="$(curl -s --max-time 10 -H "Authorization: Bearer $1" "$WEB/api/me/specialties" | grep -o '"id":[0-9]*' | cut -d: -f2)"
  [ -n "$ids" ] || return 1
  for id in $ids; do authorized_body_has "$1" '"id"' "/api/me/dentists?specialtyId=$id" || return 1; done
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
  patient_token="$(login "${DEMO_PATIENT_LOGIN:-pacientedemo}" "${DEMO_PATIENT_PASSWORD:-missing}")"
  admin_token="$(login admin "${ADMIN_PASSWORD:-missing}")"
  check "demo patient logs in"                      test -n "$patient_token"
  check "demo patient sees appointments"            authorized_body_has "$patient_token" '"status"' /api/me/appointments
  check "demo dentists exist"                       authorized_body_has "$admin_token" 'licenseNumber' /api/dentists
  check "every demo specialty offers a dentist"     every_specialty_has_a_dentist "$patient_token"
fi

echo
if [ "$failed" -eq 0 ]; then echo "All checks passed."; else echo "$failed check(s) failed."; fi
exit "$failed"
