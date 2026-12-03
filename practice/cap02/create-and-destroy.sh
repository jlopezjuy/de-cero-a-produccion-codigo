#!/usr/bin/env bash
# Chapter 2 practice: create a backend from JDL, run it, call its API, then remove every trace.
# Usage: practice/cap02/create-and-destroy.sh    Env: HEALTH_TIMEOUT (seconds, default 180), KEEP_DIR=1 to inspect the project.
set -euo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
port=8080
health_timeout="${HEALTH_TIMEOUT:-180}"
work="$(mktemp -d)"
app_pid=""
started_at=$(date +%s)

step() { printf '[%3ss] %s\n' "$(($(date +%s) - started_at))" "$*"; }

cleanup() {
  local code=$?
  step "Destroying the project"
  if [ -n "$app_pid" ] && kill -0 "$app_pid" 2> /dev/null; then
    kill "$app_pid" 2> /dev/null || true
    wait "$app_pid" 2> /dev/null || true
  fi
  # The Maven wrapper starts a child JVM: once we started the app, stop whatever still listens on its port.
  if [ -n "$app_pid" ]; then
    local left
    left="$(lsof -ti "tcp:$port" -sTCP:LISTEN 2> /dev/null || true)"
    [ -n "$left" ] && kill $left 2> /dev/null || true
  fi
  if [ -f "$work/notes/src/main/docker/services.yml" ]; then
    docker compose -f "$work/notes/src/main/docker/services.yml" down --volumes --remove-orphans > /dev/null 2>&1 || true
  fi
  if [ "${KEEP_DIR:-0}" = "1" ]; then
    step "Kept $work"
  else
    rm -rf "$work"
  fi
  if [ "$code" -eq 0 ]; then step "Done"; else step "Failed (exit $code)"; fi
  exit "$code"
}
# Check before installing the cleanup trap: the trap must never touch a process this script did not start.
if lsof -ti "tcp:$port" -sTCP:LISTEN > /dev/null 2>&1; then
  echo "Port $port is already in use; stop that process first." >&2
  rmdir "$work"
  exit 1
fi

trap cleanup EXIT

step "Generating the backend from notes.jdl"
mkdir -p "$work/notes"
# jhipster jdl only reads JDL files inside the project folder: copy it there first.
cp "$here/notes.jdl" "$work/notes/"
cd "$work/notes"
jhipster jdl notes.jdl --skip-git > "$work/generate.log" 2>&1 || { tail -20 "$work/generate.log" >&2; exit 1; }

step "Starting the app (PostgreSQL starts through Docker Compose)"
./mvnw > "$work/run.log" 2>&1 &
app_pid=$!

step "Waiting for /management/health (up to ${health_timeout}s)"
deadline=$(($(date +%s) + health_timeout))
until [ "$(curl -s -o /dev/null -w '%{http_code}' "localhost:$port/management/health" || true)" = "200" ]; do
  if [ "$(date +%s)" -ge "$deadline" ]; then
    echo "The app did not become healthy in ${health_timeout}s. Last log lines:" >&2
    tail -20 "$work/run.log" >&2
    exit 1
  fi
  sleep 1
done

step "Calling the API"
# admin/admin is the development user JHipster seeds in the generated project; it only exists in this throwaway database.
token="$(curl -sf -H 'Content-Type: application/json' -d '{"username":"admin","password":"admin"}' "localhost:$port/api/authenticate" \
  | tr -d '\n' | sed -E 's/.*"id_token" *: *"([^"]+)".*/\1/')"
[ -n "$token" ] || { echo "Login failed." >&2; exit 1; }
created="$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $token" -H 'Content-Type: application/json' \
  -d '{"title":"First note","body":"Created from the command line"}' "localhost:$port/api/notes")"
listed="$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $token" "localhost:$port/api/notes")"
anonymous="$(curl -s -o /dev/null -w '%{http_code}' "localhost:$port/api/notes")"
step "POST /api/notes -> $created, GET /api/notes -> $listed, GET without token -> $anonymous"
[ "$created" = "201" ] && [ "$listed" = "200" ] && [ "$anonymous" = "401" ]
