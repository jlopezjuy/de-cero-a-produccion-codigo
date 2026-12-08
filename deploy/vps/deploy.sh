#!/usr/bin/env bash
# Deploys DentalTurnos to a server that deploy/vps/provision.sh already prepared. Run it on YOUR machine.
#   deploy/vps/deploy.sh deploy@SERVER app.example.com
# What it does: builds the two images here, copies them and the compose files over SSH (no registry needed),
# creates the secrets file on the server the first time, and starts the stack. Running it again is an update:
# existing secrets and data are kept. Each version is tagged with its Git commit and the server keeps the last
# three, so deploy/vps/rollback.sh can go back to one of them.
# With a backup key installed, an update first backs the database up (the new version may migrate it) and the
# server keeps backing it up every day at 03:00.
# Environment: SSH_OPTS (extra ssh options), DEMO_DATA (true/false, default false),
#              BACKUP_RECIPIENT_FILE (public key made by deploy/ops/keygen.sh; needed once).
set -euo pipefail
target="${1:?usage: deploy.sh user@host domain}"
domain="${2:?usage: deploy.sh user@host domain}"
root="$(cd "$(dirname "$0")/../.." && pwd)"
# shellcheck disable=SC2206 # word splitting of the option list is intended
ssh_opts=(${SSH_OPTS:-})
remote() { ssh "${ssh_opts[@]}" "$target" "$@"; }

tag="$(git -C "$root" rev-parse --short HEAD)"
# Uncommitted changes would be deployed under the name of a commit that does not have them.
[ -z "$(git -C "$root" status --porcelain)" ] || tag="$tag-dirty"

echo "==> build images ($tag)"
docker build -q -t "dentalturnos-api:$tag" "$root/dentalturnos/backend"
docker build -q -t "dentalturnos-web:$tag" "$root/dentalturnos/web"

echo "==> copy compose files"
remote 'mkdir -p dentalturnos/deploy'
# COPYFILE_DISABLE stops macOS tar from adding AppleDouble "._*" files. The secrets file is never copied.
COPYFILE_DISABLE=1 tar -C "$root/deploy" --exclude='.env' --exclude='._*' -czf - . | remote 'tar -xzf - -C dentalturnos/deploy'

if [ -n "${BACKUP_RECIPIENT_FILE:-}" ]; then
  # Only a public key may reach the server.
  grep -q '^age1' "$BACKUP_RECIPIENT_FILE" && ! grep -q 'AGE-SECRET-KEY' "$BACKUP_RECIPIENT_FILE" ||
    { echo "BACKUP_RECIPIENT_FILE must be the .pub file, not the private key" >&2; exit 1; }
  remote 'cat > dentalturnos/backup-recipient.txt' < "$BACKUP_RECIPIENT_FILE"
fi

echo "==> copy images"
docker save "dentalturnos-api:$tag" "dentalturnos-web:$tag" | gzip | remote 'gunzip | docker load' > /dev/null

echo "==> secrets and start"
remote bash -s -- "$domain" "${DEMO_DATA:-false}" "$tag" <<'REMOTE'
set -euo pipefail
domain="$1"; demo="$2"; tag="$3"
cd dentalturnos/deploy
[ -f .env ] || bash init-env.sh
setvar() { if grep -q "^$1=" .env; then sed -i "s|^$1=.*|$1=$2|" .env; else echo "$1=$2" >> .env; fi; }
setvar DOMAIN "$domain"
setvar DEMO_DATA "$demo"
compose() { docker compose -f compose.yaml -f vps/compose.prod.yaml "$@"; }
# Back up BEFORE the new version starts and migrates the schema. If the backup fails, the update stops here.
# The data lives in the volume, so a stopped database still needs the backup.
if [ -n "$(docker volume ls -q --filter 'name=^dentalturnos-deploy_dbdata$')" ]; then
  if [ -s ../backup-recipient.txt ]; then
    [ -n "$(compose ps -q --status running db)" ] || compose up -d --wait db
    # This script arrives on standard input: nothing it runs may read from it.
    status=0; bash vps/backup.sh < /dev/null || status=$?
    # 3 means there is no data to lose, for example after a first deployment that never finished.
    [ "$status" -eq 0 ] || [ "$status" -eq 3 ] || exit "$status"
  else
    echo "WARNING: updating without a backup (no key installed; see deploy/ops/keygen.sh)" >&2
  fi
fi
# Only now: a failed backup must leave the file naming the version that is still running.
setvar TAG "$tag"
compose up -d --remove-orphans
# "up --wait" over every service reports an error when the one-shot bootstrap container exits (even with code 0),
# so wait only for the services that must keep running.
compose up -d --wait db api web caddy
compose ps --all --format 'table {{.Service}}\t{{.Status}}'
# Keep the three newest versions; the one running cannot be removed anyway.
for image in dentalturnos-api dentalturnos-web; do
  docker images --format '{{.Repository}}:{{.Tag}}' "$image" | tail -n +4 | xargs -r docker rmi > /dev/null || true
done
# Daily backup at 03:00. The line is replaced, never duplicated, so deploying again is safe.
if [ -s ../backup-recipient.txt ] && command -v crontab > /dev/null; then
  mkdir -p "$HOME/dentalturnos/backups"
  line="0 3 * * * $HOME/dentalturnos/deploy/vps/backup.sh >> $HOME/dentalturnos/backups/backup.log 2>&1 # dentalturnos-backup"
  { crontab -l 2> /dev/null | grep -v '# dentalturnos-backup' || true; echo "$line"; } | crontab -
  echo "backup schedule: daily 03:00"
fi
REMOTE
echo "Deployed. Check it with deploy/vps/smoke-https.sh"
