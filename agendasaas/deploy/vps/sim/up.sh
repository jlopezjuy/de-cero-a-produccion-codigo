#!/usr/bin/env bash
# Starts the simulated server and provisions it with the real provision.sh. Takes a few minutes the first time.
#   agendasaas/deploy/vps/sim/up.sh && agendasaas/deploy/vps/sim/deploy.sh && agendasaas/deploy/vps/sim/check.sh
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"

if docker ps -a --format '{{.Names}}' | grep -qx "$SIM_NAME"; then
  echo "$SIM_NAME already exists. Remove it first: agendasaas/deploy/vps/sim/down.sh" >&2; exit 1
fi
mkdir -p "$SIM_STATE"; chmod 700 "$SIM_STATE"
[ -f "$SIM_KEY" ] || ssh-keygen -q -t ed25519 -N '' -C agendasaas-vps-sim -f "$SIM_KEY"

echo "==> build the server image"
docker build -q -t agendasaas-vps-sim "$here"

echo "==> start the server (ssh on 127.0.0.1:$SIM_PORT, web on 127.0.0.1:80 and :443)"
# --privileged: the simulated server runs its own Docker daemon, as a VPS does.
docker run -d --name "$SIM_NAME" --privileged --hostname vps-sim \
  -v "$SIM_VOLUME:/var/lib/docker" \
  -e "PUBKEY=$(cat "$SIM_KEY.pub")" \
  -p "127.0.0.1:$SIM_PORT:22" -p 127.0.0.1:80:80 -p 127.0.0.1:443:443 \
  agendasaas-vps-sim > /dev/null
sim_wait_ssh root

echo "==> provision.sh (the same script a real server runs)"
sim_ssh root 'SIMULATION=1 bash -s' < "$here/../provision.sh"
sim_wait_ssh deploy
sim_start_docker
echo "Server ready: ssh $SIM_SSH_OPTS deploy@127.0.0.1"
