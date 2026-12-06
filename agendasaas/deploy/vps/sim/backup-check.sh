#!/usr/bin/env bash
# Proves the backup is worth something: back up, destroy data, restore, and compare. Runs against the simulated server.
# The destroyed data is the bookings table of the SIMULATED server; nothing else is touched.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"

stack='docker compose -f agendasaas/deploy/compose.yaml -f agendasaas/deploy/vps/compose.prod.yaml'
count() { sim_ssh deploy "$stack exec -T db psql -U agendasaas -d agendasaas -tAc 'select count(*) from booking'" | tr -d '\r\n'; }
step() { printf '==> %s\n' "$1"; }

before="$(count)"
[ "$before" -gt 0 ] || { echo "no bookings to protect: deploy with DEMO_DATA=true first" >&2; exit 1; }
step "bookings before: $before"

step "backup.sh"
sim_ssh deploy 'agendasaas/deploy/vps/backup.sh'
file="$(sim_ssh deploy 'ls -1t agendasaas/backups/agendasaas-*.dump | head -1')"
[ "$(sim_ssh deploy "stat -c %a $file")" = 600 ] || { echo "the backup is not mode 600" >&2; exit 1; }

step "destroy the bookings"
sim_ssh deploy "$stack exec -T db psql -U agendasaas -d agendasaas -qc 'delete from booking'"
[ "$(count)" = 0 ] || { echo "the data was not destroyed: the check proves nothing" >&2; exit 1; }

step "restore.sh"
sim_ssh deploy "agendasaas/deploy/vps/restore.sh $file"
after="$(count)"
[ "$after" = "$before" ] || { echo "after the restore there are $after bookings, expected $before" >&2; exit 1; }
step "bookings after the restore: $after (same as before)"

step "the API works again over the restored data"
"$here/check.sh"
echo "Backup and restore verified."
