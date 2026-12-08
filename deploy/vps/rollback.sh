#!/usr/bin/env bash
# Goes back to a version the server still has. Run it on YOUR machine.
#   deploy/vps/rollback.sh deploy@SERVER            # lists the available versions
#   deploy/vps/rollback.sh deploy@SERVER 1a2b3c4    # starts that one
# It only swaps the images. Database changes applied by the newer version stay in place, so this is safe only while
# the older version still works with the current schema. Otherwise, restore a backup.
# Environment: SSH_OPTS (extra ssh options).
set -euo pipefail
target="${1:?usage: rollback.sh user@host [tag]}"
tag="${2:-}"
# shellcheck disable=SC2206 # word splitting of the option list is intended
ssh_opts=(${SSH_OPTS:-})

ssh "${ssh_opts[@]}" "$target" bash -s -- "$tag" <<'REMOTE'
set -euo pipefail
tag="${1:-}"
cd dentalturnos/deploy
if [ -z "$tag" ]; then
  echo "Versions on this server (newest first):"
  docker images --format '{{.Tag}}' dentalturnos-api
  exit 0
fi
for image in dentalturnos-api dentalturnos-web; do
  docker image inspect "$image:$tag" > /dev/null 2>&1 || { echo "The server has no $image:$tag" >&2; exit 1; }
done
sed -i "s|^TAG=.*|TAG=$tag|" .env
docker compose -f compose.yaml -f vps/compose.prod.yaml up -d --wait api web caddy
echo "Running version $tag"
REMOTE
