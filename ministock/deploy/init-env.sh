#!/usr/bin/env bash
# Creates ministock/deploy/.env with fresh random secrets. Refuses to overwrite an existing file.
# The generated file is git-ignored: only .env.example is versioned.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
target="$here/.env"
if [ -e "$target" ]; then
  echo "ministock/deploy/.env already exists; not touching it. Delete it first to generate new secrets." >&2
  exit 1
fi
umask 077
hex() { openssl rand -hex "$1"; }
sed \
  -e "s|^POSTGRES_PASSWORD=.*|POSTGRES_PASSWORD=$(hex 16)|" \
  -e "s|^JWT_BASE64_SECRET=.*|JWT_BASE64_SECRET=$(openssl rand -base64 64 | tr -d '\n')|" \
  -e "s|^ADMIN_PASSWORD=.*|ADMIN_PASSWORD=$(hex 8)|" \
  -e "s|^SELLER_PASSWORD=.*|SELLER_PASSWORD=$(hex 8)|" \
  "$here/.env.example" > "$target"
echo "Wrote ministock/deploy/.env (mode 600). Passwords are in that file; nothing was printed."
