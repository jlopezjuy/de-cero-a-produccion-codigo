#!/usr/bin/env bash
# Integration tests for practice/cap02/create-and-destroy.sh. Needs the chapter 1 tools and a running Docker daemon.
set -u
here="$(cd "$(dirname "$0")" && pwd)"
script="$here/../../practice/cap02/create-and-destroy.sh"
failures=0

leftovers() {
  local containers port
  containers="$(docker ps -a --filter name=notes- --format '{{.Names}}' | wc -l | tr -d ' ')"
  port="$(lsof -ti tcp:8080 -sTCP:LISTEN 2> /dev/null | wc -l | tr -d ' ')"
  echo "containers=$containers port8080=$port"
}

# expect NAME WANT_EXIT PATTERN EXIT OUTPUT
expect() {
  local name="$1" want="$2" pattern="$3" code="$4" out="$5" left
  left="$(leftovers)"
  if [ "$code" -ne "$want" ] || ! printf '%s\n' "$out" | grep -Eq -- "$pattern" || [ "$left" != "containers=0 port8080=0" ]; then
    printf 'not ok - %s (exit %s, want %s; %s)\n%s\n' "$name" "$code" "$want" "$left" "$out"
    failures=$((failures + 1))
  else
    printf 'ok - %s\n' "$name"
  fi
}

out="$("$script" 2>&1)"; code=$?
expect "creates, calls and destroys the project" 0 'POST /api/notes -> 201, GET /api/notes -> 200, GET without token -> 401' "$code" "$out"

out="$(HEALTH_TIMEOUT=1 "$script" 2>&1)"; code=$?
expect "a failed start still destroys everything" 1 'did not become healthy' "$code" "$out"

python3 -m http.server 8080 > /dev/null 2>&1 &
blocker=$!
sleep 1
out="$("$script" 2>&1)"; code=$?
if kill -0 "$blocker" 2> /dev/null; then
  kill "$blocker"; wait "$blocker" 2> /dev/null
  expect "refuses to run when port 8080 is busy" 1 'Port 8080 is already in use' "$code" "$out"
else
  printf 'not ok - refuses to run when port 8080 is busy (it killed the process that owned the port)\n'
  failures=$((failures + 1))
fi

[ "$failures" -eq 0 ] && echo "all tests passed" || { echo "$failures test(s) failed"; exit 1; }
