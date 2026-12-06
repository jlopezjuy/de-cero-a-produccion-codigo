#!/usr/bin/env bash
# Simulates a server reboot: restarts the "machine", starts Docker again, and waits for the stack to come back
# by itself (restart: unless-stopped). Run sim/check.sh afterwards.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"
docker restart "$SIM_NAME" > /dev/null
sim_wait_ssh deploy
sim_start_docker
for _ in $(seq 1 60); do
  [ "$(sim_ssh deploy "docker ps --filter health=healthy -q | wc -l")" -ge 3 ] && { echo "Stack is back."; exit 0; }
  sleep 2
done
echo "The stack did not come back after the reboot." >&2; exit 1
