#!/usr/bin/env bash
# Replaces the server's database with a backup. Run it on YOUR machine: that is where the private key is.
#   CONFIRM=yes deploy/ops/restore.sh deploy@SERVER ~/dentalturnos-backup.key dentalturnos-....dump.age
# Order matters: first decrypt and check the file, then save the current data, and only then replace it.
# Environment: CONFIRM=yes (required), SSH_OPTS (extra ssh options).
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=age.sh
. "$here/age.sh"
usage='usage: CONFIRM=yes restore.sh user@host key backup.dump.age'
target="${1:?$usage}"
key="${2:?$usage}"
backup="${3:?$usage}"
[ -s "$key" ] && [ -s "$backup" ] || { echo "no such key or backup" >&2; exit 1; }
[ "${CONFIRM:-}" = yes ] || { echo "This REPLACES the data on $target. Repeat with CONFIRM=yes." >&2; exit 1; }
# shellcheck disable=SC2206 # word splitting of the option list is intended
ssh_opts=(${SSH_OPTS:-})
remote() { ssh ${ssh_opts[@]+"${ssh_opts[@]}"} "$target" "$@"; }
compose='docker compose -f dentalturnos/deploy/compose.yaml -f dentalturnos/deploy/vps/compose.prod.yaml'

age_image
umask 077
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT # the plain dump holds patient data: it lives only while this script runs
key_abs="$(cd "$(dirname "$key")" && pwd)/$(basename "$key")"
echo "==> decrypt and check the file (the server is not touched yet)"
docker run --rm -i -v "$key_abs:/key:ro" "$AGE_IMAGE" age -d -i /key < "$backup" > "$work/dump"
docker run --rm -i postgres:18.6 pg_restore --list < "$work/dump" > /dev/null

echo "==> save the current data, in case this backup is the wrong one"
status=0
saved="$(remote -n dentalturnos/deploy/vps/backup.sh)" || status=$?
# 3: nothing to save, which is what a restore that stopped halfway leaves behind.
if [ "$status" -ne 0 ] && [ "$status" -ne 3 ]; then
  echo "Nothing was changed. If the stack is stopped, start the database on the server first:" >&2
  echo "  $compose up -d --wait db" >&2
  exit "$status"
fi
echo "$saved"
safety="$(sed -n 's/^backup written: \([^ ]*\) .*/\1/p' <<<"$saved")"
# From here on a failure can leave the database empty and the API stopped: say how to get back.
trap 'status=$?; rm -rf "$work"
if [ "$status" -ne 0 ]; then
  echo "RESTORE FAILED: the database may be empty and the API stopped. Do not start the API yet." >&2
  if [ -n "$safety" ]; then
    echo "The data from before this run is on the server: $safety" >&2
    echo "Copy it with deploy/ops/fetch-backups.sh and run restore.sh again with that file." >&2
  else
    echo "There was no data to save before this run: run restore.sh again with the same file." >&2
  fi
fi' EXIT

echo "==> stop the API and replace the database"
remote -n "$compose stop api"
remote -n "$compose exec -T db dropdb -U dentalturnos --force --if-exists dentalturnos"
remote -n "$compose exec -T db createdb -U dentalturnos dentalturnos"
# One transaction: a load that stops halfway leaves the database empty, which backup.sh refuses to save, instead of
# a partial one that would look like a good backup.
remote "$compose exec -T db pg_restore -U dentalturnos -d dentalturnos --no-owner --single-transaction" < "$work/dump"

echo "==> start the application"
remote -n "$compose up -d --wait api"
# The data is in place from here on: a failure now is not a reason to restore something else.
trap 'rm -rf "$work"' EXIT
remote -n "$compose up -d --wait web caddy" || {
  echo "Restored from $backup, but the site did not start. Check it on the server: $compose logs web caddy" >&2
  exit 1
}
echo "Restored from $backup"
