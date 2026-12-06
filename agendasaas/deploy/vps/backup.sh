#!/usr/bin/env bash
# Dumps the AgendaSaaS database to ~/agendasaas/backups/ (custom format, mode 600) and keeps the newest KEEP files.
# Run it ON the server. deploy.sh schedules it daily; you can also run it by hand before an update.
#   agendasaas/deploy/vps/backup.sh
# Environment: KEEP (how many backups to keep, default 14).
# A backup on the same disk does not survive losing the server: copy the folder somewhere else (see the README).
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"          # agendasaas/deploy
dir="$(cd "$here/.." && pwd)/backups"
keep="${KEEP:-14}"
umask 077
mkdir -p "$dir"
file="$dir/agendasaas-$(date -u +%Y%m%d-%H%M%S).dump"
# -T: no terminal (cron has none). The dump goes through the pipe and is written by this user, never inside the container.
if ! docker compose -f "$here/compose.yaml" -f "$here/vps/compose.prod.yaml" exec -T db pg_dump -U agendasaas -Fc agendasaas > "$file"; then
  rm -f "$file"; echo "backup failed: nothing was kept" >&2; exit 1
fi
# An empty or truncated dump is worse than none: it would look like a backup.
[ "$(wc -c < "$file")" -gt 1024 ] || { rm -f "$file"; echo "backup failed: the dump is empty" >&2; exit 1; }
# shellcheck disable=SC2012 # the names are ours: timestamps without spaces
ls -1t "$dir"/agendasaas-*.dump | tail -n +"$((keep + 1))" | xargs -r rm -f
echo "backup written: $file ($(wc -c < "$file") bytes)"
