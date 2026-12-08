#!/usr/bin/env bash
# Failure cases of updates, backups and restores on the simulated server, after sim/up.sh and sim/deploy.sh
# (with BACKUP_RECIPIENT_FILE). It DROPS the demo database on the simulated server and brings it back.
#   BACKUP_KEY=~/dentalturnos-backup.key deploy/vps/sim/safety.sh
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
failures=0

check() { # description, command...
  local what="$1"; shift
  if "$@"; then echo "PASS  $what"; else echo "FAIL  $what"; failures=$((failures + 1)); fi
}
server() { sim_ssh deploy "$@" < /dev/null; }
compose='docker compose -f dentalturnos/deploy/compose.yaml -f dentalturnos/deploy/vps/compose.prod.yaml'
db() { server "$compose exec -T db $*"; }
patients() { db "psql -U dentalturnos -d dentalturnos -tAc 'select count(*) from patient'"; }
backups() { server 'ls dentalturnos/backups/*.dump.age 2> /dev/null | wc -l' | tr -d ' '; }
env_tag() { server "grep '^TAG=' dentalturnos/deploy/.env | cut -d= -f2"; }
api_image() { server "docker inspect -f '{{.Config.Image}}' dentalturnos-deploy-api-1"; }
update() { "$here/deploy.sh" > "$work/deploy.log" 2>&1; }
pretend_older_version() { # the server runs a version named "previous", so an update has something to change
  server "docker tag \$(docker inspect -f '{{.Image}}' dentalturnos-deploy-api-1) dentalturnos-api:previous
    docker tag \$(docker inspect -f '{{.Image}}' dentalturnos-deploy-web-1) dentalturnos-web:previous
    sed -i 's|^TAG=.*|TAG=previous|' dentalturnos/deploy/.env
    $compose up -d --wait api web caddy" > /dev/null 2>&1
}

echo "==> update"
update
pretend_older_version
before="$(backups)"
update
check "an update backs the database up" test "$(backups)" -gt "$before"
check "an update starts the new version" test "$(api_image)" != dentalturnos-api:previous

echo "==> update with a backup that fails"
pretend_older_version
server 'cp dentalturnos/backup-recipient.txt recipient.bak && echo not-a-key > dentalturnos/backup-recipient.txt'
status=0; update || status=$?
server 'mv recipient.bak dentalturnos/backup-recipient.txt'
check "the update stops" test "$status" -ne 0
check "the server keeps naming the version it runs" test "$(env_tag)" = previous

echo "==> update while the database is stopped"
pretend_older_version
server 'docker stop dentalturnos-deploy-db-1' > /dev/null
before="$(backups)"
check "the update succeeds" update
check "the data is backed up before the update" test "$(backups)" -gt "$before"
check "the new version starts" test "$(api_image)" != dentalturnos-api:previous

patients_before="$(patients)"
[ "$patients_before" -gt 0 ] || { echo "FAIL  the simulated server has no demo patients"; exit 1; }
server dentalturnos/deploy/vps/backup.sh > /dev/null
"$ops/fetch-backups.sh" "$target" "$work/offsite" > /dev/null
# shellcheck disable=SC2012 # the names are ours: timestamps without spaces
copy="$(ls -1t "$work"/offsite/*.dump.age | head -n 1)"
restore() { CONFIRM=yes "$ops/restore.sh" "$target" "$key" "$copy" > "$work/restore.log" 2>&1; }

echo "==> a restore cut after dropping the database"
server "$compose stop api" > /dev/null 2>&1
db "dropdb -U dentalturnos --force dentalturnos"
check "running restore.sh again works" restore
check "the patients are back" test "$(patients 2> /dev/null)" = "$patients_before"

echo "==> a restore cut after creating the empty database"
server "$compose stop api" > /dev/null 2>&1
db "dropdb -U dentalturnos --force --if-exists dentalturnos"
db "createdb -U dentalturnos dentalturnos"
before="$(backups)"
status=0; server dentalturnos/deploy/vps/backup.sh > "$work/backup.log" 2>&1 || status=$?
check "an empty database is not reported as a backup" test "$status" -ne 0
check "no backup file is left for it" test "$(backups)" = "$before"
check "running restore.sh again works" restore
check "the patients are back" test "$(patients 2> /dev/null)" = "$patients_before"

echo "==> a restore that fails while loading the data"
# A backup cut short: its table of contents reads fine, so the failure only shows halfway through the load.
. "$ops/age.sh"
age_image
docker run --rm -i -v "$key:/key:ro" "$AGE_IMAGE" age -d -i /key < "$copy" > "$work/plain"
head -c "$(($(wc -c < "$work/plain") * 9 / 10))" "$work/plain" |
  docker run --rm -i "$AGE_IMAGE" age -r "$(cat "$key.pub")" > "$work/cut.dump.age"
status=0
CONFIRM=yes "$ops/restore.sh" "$target" "$key" "$work/cut.dump.age" > "$work/cut.log" 2>&1 || status=$?
check "the restore fails" test "$status" -ne 0
status=0; server dentalturnos/deploy/vps/backup.sh > "$work/backup.log" 2>&1 || status=$?
check "the half-loaded database is not accepted as a backup" test "$status" -ne 0
check "running restore.sh with the good copy works" restore
check "the patients are back" test "$(patients 2> /dev/null)" = "$patients_before"

echo "==> restore after the whole stack was removed"
server "$compose down" > /dev/null 2>&1
status=0; restore || status=$?
check "restore.sh stops without touching anything" test "$status" -ne 0
check "it says how to start the database" grep -q 'up -d --wait db' "$work/restore.log"
server "$compose up -d --wait db" > /dev/null 2>&1
check "restore.sh then works" restore
check "the whole site is back" test "$(server "$compose ps --status running --services" | grep -cE '^(db|api|web|caddy)$')" = 4

echo "$failures failure(s)"
[ "$failures" -eq 0 ]
