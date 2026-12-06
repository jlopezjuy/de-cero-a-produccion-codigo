#!/usr/bin/env bash
# Deploys AgendaSaaS to a server that agendasaas/deploy/vps/provision.sh already prepared. Run it on YOUR machine.
#   agendasaas/deploy/vps/deploy.sh deploy@SERVER app.example.com
# What it does: builds the two images here, copies them and the compose files over SSH (no registry needed),
# creates the secrets file on the server the first time, starts the stack and schedules the daily database backup.
# Running it again is an update: existing secrets and data are kept.
# Environment: SSH_OPTS (extra ssh options), DEMO_DATA (true/false, default false).
set -euo pipefail
target="${1:?usage: deploy.sh user@host domain}"
domain="${2:?usage: deploy.sh user@host domain}"
root="$(cd "$(dirname "$0")/../.." && pwd)"
# shellcheck disable=SC2206 # word splitting of the option list is intended
ssh_opts=(${SSH_OPTS:-})
remote() { ssh "${ssh_opts[@]}" "$target" "$@"; }

echo "==> build images"
docker build -q -t agendasaas-api:local "$root/backend"
docker build -q -t agendasaas-web:local "$root/web"

echo "==> copy compose files and the demo seed"
remote 'mkdir -p agendasaas/deploy agendasaas/seed'
# COPYFILE_DISABLE stops macOS tar from adding AppleDouble "._*" files. The secrets file is never copied.
COPYFILE_DISABLE=1 tar -C "$root/deploy" --exclude='.env' --exclude='._*' -czf - . | remote 'tar -xzf - -C agendasaas/deploy'
COPYFILE_DISABLE=1 tar -C "$root/seed" --exclude='._*' -czf - . | remote 'tar -xzf - -C agendasaas/seed'

echo "==> copy images"
docker save agendasaas-api:local agendasaas-web:local | gzip | remote 'gunzip | docker load' > /dev/null

echo "==> secrets, start and backup schedule"
remote bash -s -- "$domain" "${DEMO_DATA:-false}" <<'REMOTE'
set -euo pipefail
domain="$1"; demo="$2"
cd agendasaas/deploy
[ -f .env ] || bash init-env.sh
setvar() { if grep -q "^$1=" .env; then sed -i "s|^$1=.*|$1=$2|" .env; else echo "$1=$2" >> .env; fi; }
setvar DOMAIN "$domain"
setvar DEMO_DATA "$demo"
compose() { docker compose -f compose.yaml -f vps/compose.prod.yaml "$@"; }
compose up -d --remove-orphans
# "up --wait" over every service reports an error when the one-shot bootstrap container exits (even with code 0),
# so wait only for the services that must keep running.
compose up -d --wait db api web caddy
compose ps --all --format 'table {{.Service}}\t{{.Status}}'
# Daily backup at 03:00. The line is replaced, never duplicated, so deploying again is safe.
if command -v crontab > /dev/null; then
  line="0 3 * * * $HOME/agendasaas/deploy/vps/backup.sh >> $HOME/agendasaas/backups/backup.log 2>&1 # agendasaas-backup"
  mkdir -p "$HOME/agendasaas/backups"
  { crontab -l 2> /dev/null | grep -v '# agendasaas-backup' || true; echo "$line"; } | crontab -
  echo "backup schedule: $(crontab -l | grep -c '# agendasaas-backup') entry (daily 03:00)"
else
  echo "no crontab here: schedule agendasaas/deploy/vps/backup.sh yourself"
fi
REMOTE
echo "Deployed. Check it with agendasaas/deploy/vps/smoke-https.sh"
