#!/usr/bin/env bash
# Tests for scripts/check-env.sh using stub binaries on PATH.
set -u
here="$(cd "$(dirname "$0")" && pwd)"
script="$here/../check-env.sh"
failures=0

# make_stubs DIR KEY=VERSION... (a version of "-" means the tool is missing)
make_stubs() {
  local dir="$1"; shift
  local java="21.0.12.1" node="24.21.0" npm="11.19.0" jhipster="9.4.0" docker="29.9.3" compose="5.7.1" daemon="up" git="2.55.0" fvm="4.0.5"
  local kv
  for kv in "$@"; do eval "$kv"; done
  mkdir -p "$dir"
  [ "$java" != "-" ] && printf '#!/bin/sh\necho "openjdk version \\"%s\\" 2026-08-18 LTS" >&2\n' "$java" > "$dir/java"
  [ "$node" != "-" ] && printf '#!/bin/sh\necho v%s\n' "$node" > "$dir/node"
  [ "$npm" != "-" ] && printf '#!/bin/sh\necho %s\n' "$npm" > "$dir/npm"
  [ "$jhipster" != "-" ] && printf '#!/bin/sh\necho "INFO! Using bundled JHipster"\necho %s\n' "$jhipster" > "$dir/jhipster"
  [ "$git" != "-" ] && printf '#!/bin/sh\necho "git version %s"\n' "$git" > "$dir/git"
  [ "$fvm" != "-" ] && printf '#!/bin/sh\necho %s\n' "$fvm" > "$dir/fvm"
  if [ "$docker" != "-" ]; then
    local info='echo 29.9.3'; [ "$daemon" = "down" ] && info='echo "Cannot connect to the Docker daemon" >&2; exit 1'
    cat > "$dir/docker" <<STUB
#!/bin/sh
case "\$1" in
  --version) echo "Docker version $docker, build 5457199" ;;
  compose) echo "Docker Compose version v$compose" ;;
  info) $info ;;
esac
STUB
  fi
  chmod +x "$dir"/* 2>/dev/null
}

# run_case NAME EXPECTED_EXIT EXPECTED_PATTERN [KEY=VERSION...]
run_case() {
  local name="$1" want_exit="$2" pattern="$3"; shift 3
  local dir; dir="$(mktemp -d)"
  make_stubs "$dir/bin" "$@"
  local repo="${REPO_DIR_NAME:-repo}"
  mkdir -p "$dir/$repo/scripts" && cp "$script" "$dir/$repo/scripts/check-env.sh"
  local out code
  out="$(PATH="$dir/bin:/usr/bin:/bin" /bin/bash "$dir/$repo/scripts/check-env.sh" 2>&1)"; code=$?
  rm -rf "$dir"
  if [ "$code" -ne "$want_exit" ] || ! printf '%s\n' "$out" | grep -Eq -- "$pattern"; then
    printf 'not ok - %s (exit %s, want %s; pattern %s)\n%s\n' "$name" "$code" "$want_exit" "$pattern" "$out"
    failures=$((failures + 1))
  else
    printf 'ok - %s\n' "$name"
  fi
}

run_case "all tools at the frozen versions pass" 0 '^All 10 checks passed'
run_case "every line reports the detected version" 0 '^OK +JHipster +9\.4\.0'
run_case "Java 17 is rejected" 1 '^FAIL +Java +17\.0\.2' java=17.0.2
run_case "Java 25 is accepted" 0 '^OK +Java +25\.0\.1' java=25.0.1
run_case "a different JHipster version is rejected" 1 '^FAIL +JHipster +9\.3\.0 +\(need 9\.4\.0:' jhipster=9.3.0
run_case "a missing tool is reported as not found" 1 '^FAIL +JHipster +not found' jhipster=-
run_case "Node 22.18 passes with a warning" 0 '^WARN +Node\.js +22\.18\.0' node=22.18.0
run_case "Node 22.17 is rejected" 1 '^FAIL +Node\.js +22\.17\.0' node=22.17.0
run_case "Node 23 is rejected" 1 '^FAIL +Node\.js +23\.11\.0' node=23.11.0
run_case "a stopped Docker daemon is rejected" 1 '^FAIL +Docker daemon +not running' daemon=down
run_case "Compose v1 is rejected" 1 '^FAIL +Docker Compose +1\.29\.2' compose=1.29.2
REPO_DIR_NAME="my repo" run_case "a project path with spaces is rejected" 1 '^FAIL +Project path +.*contains spaces'
run_case "a path without spaces is reported as fine" 0 '^OK +Project path'
run_case "the summary counts failures" 1 '^2 of 10 checks failed' java=17.0.2 fvm=3.2.1

[ "$failures" -eq 0 ] && echo "all tests passed" || { echo "$failures test(s) failed"; exit 1; }
