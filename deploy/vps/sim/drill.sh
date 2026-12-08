#!/usr/bin/env bash
# Operations drill against the simulated server, after sim/up.sh and sim/deploy.sh (with BACKUP_RECIPIENT_FILE).
# It proves that the backup is encrypted, that a copy outside the server restores, and that the monitor notices
# a dead database. It DELETES the demo appointments on the simulated server and brings them back.
#   BACKUP_KEY=~/dentalturnos-backup.key deploy/vps/sim/drill.sh
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"
ops="$here/../../ops"
key="${BACKUP_KEY:?set BACKUP_KEY to the private key made by deploy/ops/keygen.sh}"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
export SSH_OPTS="$SIM_SSH_OPTS"
target=deploy@127.0.0.1

sql() { sim_ssh deploy "docker exec dentalturnos-deploy-db-1 psql -U dentalturnos -d dentalturnos -tAc \"$1\""; }
count() { sql 'select count(*) from appointment'; }
fail() { echo "FAIL  $1" >&2; exit 1; }
pass() { echo "PASS  $1"; }
ca="$work/caddy-root.crt"
sim_ssh deploy 'docker exec dentalturnos-deploy-caddy-1 cat /data/caddy/pki/authorities/local/root.crt' > "$ca"
watch() { # -> exit code of one monitor check
  STATE_DIR="$work/watch" FAILS=2 ALERT_CMD="cat >> $work/alerts" \
  CURL_OPTS="--cacert $ca --resolve $SIM_DOMAIN:443:127.0.0.1" "$ops/watch.sh" "$SIM_DOMAIN"
}

before="$(count)"
[ "$before" -gt 0 ] || fail "the simulated server has no demo appointments to protect"

sim_ssh deploy dentalturnos/deploy/vps/backup.sh
"$ops/fetch-backups.sh" "$target" "$work/offsite"
# shellcheck disable=SC2012 # the names are ours: timestamps without spaces
copy="$(ls -1t "$work"/offsite/*.dump.age | head -n 1)"
[ "$(head -c 21 "$copy")" = "age-encryption.org/v1" ] || fail "the copy is not encrypted"
pass "an encrypted copy left the server"

verified="$("$ops/verify-backup.sh" "$key" "$copy")"
grep -q "appointment: $before\$" <<<"$verified" || fail "the copy does not restore the $before appointments: $verified"
pass "the copy restores in a throwaway database ($before appointments)"

sql 'delete from appointment' > /dev/null
[ "$(count)" = 0 ] || fail "could not simulate the data loss"
CONFIRM=yes "$ops/restore.sh" "$target" "$key" "$copy"
[ "$(count)" = "$before" ] || fail "restore brought back $(count) of $before appointments"
pass "restore brought the $before appointments back"

watch || fail "the monitor reports a healthy server as down"
sim_ssh deploy 'docker stop dentalturnos-deploy-db-1' > /dev/null
sleep 5
watch && fail "the monitor did not notice the dead database"
watch && fail "the monitor did not notice the dead database"
[ "$(grep -c DOWN "$work/alerts")" = 1 ] || fail "expected exactly one DOWN alert"
pass "the monitor alerts once when the database dies"

sim_ssh deploy 'docker start dentalturnos-deploy-db-1' > /dev/null
for _ in $(seq 1 30); do watch && break; sleep 2; done
[ "$(grep -c RECOVERED "$work/alerts")" = 1 ] || fail "expected one RECOVERED notice"
pass "the monitor reports the recovery"
