#!/usr/bin/env bash
# Restores a backup made by backup.sh. Run it ON the server. It REPLACES the current data.
#   agendasaas/deploy/vps/restore.sh ~/agendasaas/backups/agendasaas-20261206-030000.dump
# It stops the API (so nothing writes while the data is replaced), restores, and starts the API again.
set -euo pipefail
file="${1:?usage: restore.sh path/to/backup.dump}"
[ -s "$file" ] || { echo "no such backup: $file" >&2; exit 1; }
here="$(cd "$(dirname "$0")/.." && pwd)"
compose() { docker compose -f "$here/compose.yaml" -f "$here/vps/compose.prod.yaml" "$@"; }
echo "==> stop the API"
compose stop api
echo "==> restore (replaces everything in the database)"
compose exec -T db pg_restore -U agendasaas -d agendasaas --clean --if-exists --no-owner --exit-on-error < "$file"
echo "==> start the API"
compose up -d --wait api
echo "Restored from $file"
