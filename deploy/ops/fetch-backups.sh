#!/usr/bin/env bash
# Copies the server's backups to a folder on YOUR machine (or any machine that is not the server).
#   deploy/ops/fetch-backups.sh deploy@SERVER ~/dentalturnos-backups
# It pulls, and never deletes: someone who takes over the server cannot erase the copies you already have.
# Environment: SSH_OPTS (extra ssh options).
set -euo pipefail
target="${1:?usage: fetch-backups.sh user@host folder}"
dir="${2:?usage: fetch-backups.sh user@host folder}"
# shellcheck disable=SC2206 # word splitting of the option list is intended
ssh_opts=(${SSH_OPTS:-})
remote() { ssh -n ${ssh_opts[@]+"${ssh_opts[@]}"} "$target" "$@"; }
umask 077
mkdir -p "$dir"
list="$(remote 'cd dentalturnos/backups 2> /dev/null && ls -1 dentalturnos-*.dump.age')" || { echo "the server has no backups" >&2; exit 1; }
copied=0
while IFS= read -r name; do
  [ -e "$dir/$name" ] && continue
  remote "cat 'dentalturnos/backups/$name'" > "$dir/$name.part"
  mv "$dir/$name.part" "$dir/$name"
  copied=$((copied + 1))
done <<<"$list"
echo "$copied new backup(s) copied to $dir"
