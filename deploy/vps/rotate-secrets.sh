#!/usr/bin/env bash
# Replaces the database password and the key that signs the sessions. Run it ON the server, when either may have
# leaked. Every open session ends: people have to sign in again. The site is down while the API restarts.
# If it stops halfway, run it again: it reaches PostgreSQL without the old password, so it always recovers.
# It does NOT change the admin's password (POST /api/account/change-password) or the backup key (see deploy/ops/keygen.sh).
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"          # dentalturnos/deploy
cd "$here"
compose() { docker compose -f compose.yaml -f vps/compose.prod.yaml "$@"; }
[ -f .env ] || { echo "no secrets file at $here/.env" >&2; exit 1; }
umask 077
db_password="$(openssl rand -hex 16)"
jwt_secret="$(openssl rand -base64 64 | tr -d '\n')"

# Prepare the new file first: if this fails, nothing has changed.
while IFS= read -r line; do
  case "$line" in
    POSTGRES_PASSWORD=*) printf 'POSTGRES_PASSWORD=%s\n' "$db_password" ;;
    JWT_BASE64_SECRET=*) printf 'JWT_BASE64_SECRET=%s\n' "$jwt_secret" ;;
    *) printf '%s\n' "$line" ;;
  esac
done < .env > .env.new

# The next two steps must happen together: a dropped SSH session must not stop the script between them.
trap '' HUP INT TERM
trap 'status=$?; [ "$status" -eq 0 ] || echo "Rotation did not finish: run this script again." >&2' EXIT

# PostgreSQL keeps the password it was created with: changing the file alone would lock the API out.
# The statement travels on stdin so that the password does not show up in the process list.
printf "ALTER USER dentalturnos PASSWORD '%s';\n" "$db_password" |
  compose exec -T db psql -q -v ON_ERROR_STOP=1 -U dentalturnos -d dentalturnos
mv .env.new .env
trap - HUP INT TERM
compose up -d --wait db api
echo "Secrets rotated. Every previous session is closed."
