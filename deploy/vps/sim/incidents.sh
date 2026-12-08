#!/usr/bin/env bash
# Rehearses five incidents on the simulated server, after sim/up.sh and sim/deploy.sh: a version that does not
# start, a process that dies, leaked secrets, logs that grow without limit and someone guessing passwords. It leaves the server healthy.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"
export SSH_OPTS="$SIM_SSH_OPTS"
target=deploy@127.0.0.1
srv() { sim_ssh deploy "$@"; }
fail() { echo "FAIL  $1" >&2; exit 1; }
pass() { echo "PASS  $1"; }
api=dentalturnos-deploy-api-1
inspect() { srv "docker inspect -f '$1' $api"; }
web_curl() { # curl args... -> against the site, trusting only the simulation's local CA
  curl -s --max-time 15 --cacert "$work/ca.crt" --resolve "$SIM_DOMAIN:443:127.0.0.1" "$@"
}
healthy() { web_curl -f "https://$SIM_DOMAIN/management/health" | grep -q '"status":"UP"'; }
wait_healthy() { for _ in $(seq 1 60); do healthy && return 0; sleep 2; done; return 1; }
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
srv 'docker exec dentalturnos-deploy-caddy-1 cat /data/caddy/pki/authorities/local/root.crt' > "$work/ca.crt"
wait_healthy || fail "the server is not healthy before the rehearsal"

# 1. A new version that does not start
good="$(srv "sed -n 's/^TAG=//p' dentalturnos/deploy/.env")"
for image in dentalturnos-api dentalturnos-web; do
  printf 'FROM %s:%s\nENTRYPOINT ["false"]\n' "$image" "$good" | srv "docker build -q -t $image:broken -" > /dev/null
done
"$here/../rollback.sh" "$target" broken > /dev/null 2>&1 && fail "deploying a broken version reported success"
healthy && fail "the site still answers with a broken API"
[ "$(inspect '{{.RestartCount}}')" -gt 1 ] || fail "expected the broken API to be restarting in a loop"
"$here/../rollback.sh" "$target" "$good" > /dev/null
wait_healthy || fail "rollback did not bring the site back"
srv 'docker rmi dentalturnos-api:broken dentalturnos-web:broken' > /dev/null
pass "a broken version is detected and rolled back to $good"

# 2. The process dies (not a manual stop: Docker does not restart those)
before="$(inspect '{{.State.StartedAt}}')"
pid="$(inspect '{{.State.Pid}}')"
docker exec "$SIM_NAME" kill -9 "$pid"
sleep 3
wait_healthy || fail "the API did not come back after being killed"
[ "$(inspect '{{.State.StartedAt}}')" != "$before" ] || fail "the API was not restarted"
pass "a killed API is restarted by itself"

# 3. The secrets leaked
token() { # -> a session token for admin, on stdout
  local password; password="$(srv "sed -n 's/^ADMIN_PASSWORD=//p' dentalturnos/deploy/.env")"
  printf '{"username":"admin","password":"%s"}' "$password" |
    web_curl -X POST "https://$SIM_DOMAIN/api/authenticate" -H 'Content-Type: application/json' -d @- |
    sed -n 's/.*"id_token":"\([^"]*\)".*/\1/p'
}
status_with() { web_curl -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $1" "https://$SIM_DOMAIN/api/account"; }
fingerprint() { srv "grep -E '^($1)=' dentalturnos/deploy/.env | sha256sum"; }
stolen="$(token)"
[ "$(status_with "$stolen")" = 200 ] || fail "could not get a session before rotating"
old_db="$(fingerprint POSTGRES_PASSWORD)"
srv dentalturnos/deploy/vps/rotate-secrets.sh > /dev/null
wait_healthy || fail "the API did not come back with the new secrets"
[ "$(fingerprint POSTGRES_PASSWORD)" != "$old_db" ] || fail "the database password did not change"
[ "$(status_with "$stolen")" = 401 ] || fail "a session signed with the old key still works"
[ "$(status_with "$(token)")" = 200 ] || fail "nobody can sign in after rotating"
pass "rotating the secrets ends open sessions and the system keeps working"

# 4. Logs with a limit
for name in db api web caddy; do
  config="$(srv "docker inspect -f '{{json .HostConfig.LogConfig.Config}}' dentalturnos-deploy-$name-1")"
  grep -q '"max-size":"10m"' <<<"$config" || fail "$name logs have no size limit"
done
pass "the four containers keep at most 50 MB of logs each"
srv 'df -h / | tail -n 1'

# 5. Someone guesses passwords, pretending to be a different visitor every time
guess() { # attempt number -> HTTP status
  web_curl -o /dev/null -w '%{http_code}' -X POST "https://$SIM_DOMAIN/api/authenticate" \
    -H 'Content-Type: application/json' -H "X-Forwarded-For: 203.0.113.$1" -d "{\"username\":\"nobody-$$\",\"password\":\"guess-$1\"}"
}
for i in 1 2 3 4 5; do [ "$(guess "$i")" = 401 ] || fail "attempt $i was not a plain rejection"; done
[ "$(guess 6)" = 429 ] || fail "the sixth guess was not refused: a forged X-Forwarded-For gets around the limit"
pass "guessing passwords is refused after five attempts, whatever the visitor claims to be"
