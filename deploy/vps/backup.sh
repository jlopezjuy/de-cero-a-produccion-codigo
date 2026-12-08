#!/usr/bin/env bash
# Dumps the DentalTurnos database, encrypted, to ~/dentalturnos/backups/ and keeps the newest KEEP files.
# Run it ON the server. deploy.sh runs it before every update and schedules it daily.
# The server only has the public key (~/dentalturnos/backup-recipient.txt), so it cannot read its own backups.
# Environment: KEEP (how many backups to keep, default 14).
# A backup on the same disk does not survive losing the server: deploy/ops/fetch-backups.sh takes it elsewhere.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"          # dentalturnos/deploy
base="$(cd "$here/.." && pwd)"
recipient="$base/backup-recipient.txt"
dir="$base/backups"
keep="${KEEP:-14}"
[ -s "$recipient" ] || { echo "backup failed: no public key at $recipient (see deploy/ops/keygen.sh)" >&2; exit 1; }
umask 077
mkdir -p "$dir"
file="$dir/dentalturnos-$(date -u +%Y%m%d-%H%M%S-%N).dump.age"
compose() { docker compose -f "$here/compose.yaml" -f "$here/vps/compose.prod.yaml" "$@"; }
# -T: no terminal (cron has none). The plain dump only exists inside the pipe, never on disk.
# Written as .part first: an interrupted dump must not look like a backup.
if ! compose exec -T db pg_dump -U dentalturnos -Fc dentalturnos | age -r "$(cat "$recipient")" -o "$file.part"; then
  rm -f "$file.part"; echo "backup failed: nothing was kept" >&2; exit 1
fi
[ "$(wc -c < "$file.part")" -gt 1024 ] || { rm -f "$file.part"; echo "backup failed: the dump is empty" >&2; exit 1; }
mv "$file.part" "$file"
# shellcheck disable=SC2012 # the names are ours: timestamps without spaces
ls -1t "$dir"/dentalturnos-*.dump.age | tail -n +"$((keep + 1))" | xargs -r rm -f
echo "backup written: $file ($(wc -c < "$file") bytes, encrypted)"
