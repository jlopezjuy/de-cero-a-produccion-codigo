#!/usr/bin/env bash
# Shared settings of the simulated server. Sourced by the other sim scripts.
# The key pair lives OUTSIDE the repository: it is only worth something to this throwaway container.
SIM_NAME=dentalturnos-vps-sim
SIM_VOLUME=dentalturnos-vps-sim-docker
SIM_STATE="${SIM_STATE:-${XDG_CACHE_HOME:-$HOME/.cache}/dentalturnos-vps-sim}"
SIM_KEY="$SIM_STATE/id_ed25519"
SIM_PORT=2222
SIM_DOMAIN=dentalturnos.localhost
# Host keys change every time the container is recreated, so the simulation does not pin them. A real server must.
SIM_SSH_OPTS="-i $SIM_KEY -p $SIM_PORT -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null -o LogLevel=ERROR -o ConnectTimeout=5 -o BatchMode=yes"
sim_ssh() { local user="$1"; shift; ssh $SIM_SSH_OPTS "$user@127.0.0.1" "$@"; }
sim_wait_ssh() { # user
  for _ in $(seq 1 30); do sim_ssh "$1" true 2> /dev/null && return 0; sleep 1; done
  echo "ssh as $1 did not come up" >&2; return 1
}
sim_start_docker() { # dockerd needs no systemd: start it in the background and wait for the socket
  docker exec -d "$SIM_NAME" sh -c 'pgrep -x dockerd > /dev/null || dockerd > /var/log/dockerd.log 2>&1'
  for _ in $(seq 1 60); do sim_ssh deploy docker info > /dev/null 2>&1 && return 0; sleep 1; done
  echo "dockerd did not start; see: docker exec $SIM_NAME tail /var/log/dockerd.log" >&2; return 1
}
