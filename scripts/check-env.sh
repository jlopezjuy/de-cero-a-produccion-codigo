#!/usr/bin/env bash
# Checks that the tools used in the book are installed at the versions it was tested with.
# Usage: scripts/check-env.sh    Exit code: 0 when every check passes (warnings allowed), 1 otherwise.
set -u

total=0
failed=0

# report STATUS NAME DETAIL
report() {
  printf '%-5s %-15s %s\n' "$1" "$2" "$3"
  total=$((total + 1))
  if [ "$1" = "FAIL" ]; then failed=$((failed + 1)); fi
}

# version_ge A B: true when dotted version A >= B (first three parts compared numerically).
version_ge() {
  local IFS=.
  local -a a b
  a=($1)
  b=($2)
  local i x y
  for i in 0 1 2; do
    x=${a[i]:-0}
    y=${b[i]:-0}
    if ((10#$x > 10#$y)); then return 0; fi
    if ((10#$x < 10#$y)); then return 1; fi
  done
  return 0
}

# detect CMD [ARGS...]: prints the first version number the command outputs; fails if the command is missing.
detect() {
  command -v "$1" > /dev/null 2>&1 || return 1
  "$@" 2>&1 | grep -Eo '[0-9]+(\.[0-9]+)+' | head -n 1
}

# check_min NAME MIN CMD [ARGS...]
check_min() {
  local name="$1" min="$2" v
  shift 2
  if ! v="$(detect "$@")" || [ -z "$v" ]; then
    report FAIL "$name" "not found"
  elif version_ge "$v" "$min"; then
    report OK "$name" "$v"
  else
    report FAIL "$name" "$v (need $min or later)"
  fi
}

# Verified with modernizer-maven-plugin 3.5.0 (the version JHipster 9.4.0 configures): `./mvnw verify` fails with a bare
# IllegalArgumentException when the project path contains a space.
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
case "$root" in
  *" "*) report FAIL "Project path" "$root contains spaces (Maven's modernizer plugin fails on them; move the repository)" ;;
  *) report OK "Project path" "no spaces" ;;
esac

check_min "Java" 21 java -version

if ! node="$(detect node --version)" || [ -z "$node" ]; then
  report FAIL "Node.js" "not found"
elif version_ge "$node" 24.11.0; then
  report OK "Node.js" "$node"
elif version_ge "$node" 22.18.0 && ! version_ge "$node" 23; then
  report WARN "Node.js" "$node (Node 22 support ends 2027-04-30; Node 24 is recommended)"
else
  report FAIL "Node.js" "$node (need 24.11 or later, or 22.18 or later in the 22 line)"
fi

check_min "npm" 10 npm --version

if ! jh="$(detect jhipster --version)" || [ -z "$jh" ]; then
  report FAIL "JHipster" "not found"
elif [ "$jh" = "9.4.0" ]; then
  report OK "JHipster" "$jh"
else
  report FAIL "JHipster" "$jh (need 9.4.0: npm install -g generator-jhipster@9.4.0)"
fi

check_min "Docker" 29 docker --version
if ! command -v docker > /dev/null 2>&1; then
  report FAIL "Docker daemon" "not checked (docker not found)"
elif docker info --format '{{.ServerVersion}}' > /dev/null 2>&1; then
  report OK "Docker daemon" "running"
else
  report FAIL "Docker daemon" "not running (start Docker Desktop or the docker service)"
fi
check_min "Docker Compose" 2 docker compose version
check_min "Git" 2.40 git --version
check_min "FVM" 4 fvm --version

echo
if [ "$failed" -eq 0 ]; then
  echo "All $total checks passed."
else
  echo "$failed of $total checks failed."
  exit 1
fi
