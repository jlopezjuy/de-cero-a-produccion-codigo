#!/usr/bin/env bash
# Removes the simulated server, its Docker data and its key pair.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"
docker rm -f "$SIM_NAME" > /dev/null 2>&1 || true
docker volume rm "$SIM_VOLUME" > /dev/null 2>&1 || true
docker rmi dentalturnos-vps-sim > /dev/null 2>&1 || true
rm -rf "$SIM_STATE"
echo "Simulated server removed."
