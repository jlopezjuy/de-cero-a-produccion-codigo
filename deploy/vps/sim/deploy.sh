#!/usr/bin/env bash
# Runs the real deploy.sh against the simulated server.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=common.sh
. "$here/common.sh"
SSH_OPTS="$SIM_SSH_OPTS" DEMO_DATA="${DEMO_DATA:-true}" "$here/../deploy.sh" deploy@127.0.0.1 "$SIM_DOMAIN"
