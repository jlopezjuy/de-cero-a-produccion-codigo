#!/usr/bin/env bash
# Runs on your machine the same commands as the jobs in .github/workflows/ci.yml, so a red CI can be reproduced
# without pushing. It does NOT prove the workflow file itself works: only a run on GitHub does.
# Usage: scripts/ci-local.sh [backend] [web] [mobile] [stack] [repository] [ministock] [ministock-web] [ministock-mobile] [ministock-stack] [agendasaas] [agendasaas-web] [agendasaas-mobile] [agendasaas-stack]     (no argument = the first five; the MiniStock and AgendaSaaS ones only when named)
# Needs: Java 21, Node 24, FVM (Flutter 3.50.0), Docker. Run it from a path without spaces (the Maven modernizer plugin).
set -uo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
jobs=("$@")
[ ${#jobs[@]} -gt 0 ] || jobs=(backend web mobile stack repository)
failed=()

run_job() { # name, directory, command...
  local name="$1" dir="$2"; shift 2
  printf '\n=== %s ===\n' "$name"
  if (cd "$root/$dir" && "$@"); then printf '=== %s: ok ===\n' "$name"; else printf '=== %s: FAILED ===\n' "$name"; failed+=("$name"); fi
}

stack_job() {
  deploy/init-env.sh \
    && docker compose -f deploy/compose.yaml up --build -d --wait --wait-timeout 600 \
    && deploy/smoke.sh
  local code=$?
  [ $code -eq 0 ] || docker compose -f deploy/compose.yaml logs --no-color --tail 200
  docker compose -f deploy/compose.yaml down -v
  rm -f deploy/.env
  return $code
}

ministock_stack_job() {
  ministock/deploy/init-env.sh \
    && docker compose -f ministock/deploy/compose.yaml up --build -d --wait --wait-timeout 600 api web db \
    && DEMO_DATA=true docker compose -f ministock/deploy/compose.yaml up -d bootstrap \
    && sleep 10 && DEMO_DATA=true ministock/deploy/smoke.sh
  local code=$?
  [ $code -eq 0 ] || docker compose -f ministock/deploy/compose.yaml logs --no-color --tail 200
  docker compose -f ministock/deploy/compose.yaml down -v
  rm -f ministock/deploy/.env
  return $code
}

agendasaas_stack_job() {
  agendasaas/deploy/init-env.sh \
    && docker compose -f agendasaas/deploy/compose.yaml up --build -d --wait --wait-timeout 600 api web db \
    && DEMO_DATA=true docker compose -f agendasaas/deploy/compose.yaml up -d bootstrap \
    && sleep 10 && DEMO_DATA=true agendasaas/deploy/smoke.sh
  local code=$?
  [ $code -eq 0 ] || docker compose -f agendasaas/deploy/compose.yaml logs --no-color --tail 200
  docker compose -f agendasaas/deploy/compose.yaml down -v
  rm -f agendasaas/deploy/.env
  return $code
}

for job in "${jobs[@]}"; do
  case "$job" in
    backend)    run_job backend dentalturnos/backend ./mvnw -B -ntp verify ;;
    ministock)  run_job ministock ministock/backend ./mvnw -B -ntp verify ;;
    agendasaas) run_job agendasaas agendasaas/backend ./mvnw -B -ntp verify ;;
    agendasaas-mobile) run_job agendasaas-mobile agendasaas/mobile bash -c 'fvm flutter pub get && fvm flutter analyze && fvm flutter test' ;;
    agendasaas-web) run_job agendasaas-web agendasaas/web bash -c 'npm ci && npm test -- --watch=false && npm run build' ;;
    ministock-web) run_job ministock-web ministock/web bash -c 'npm ci && npm test -- --watch=false && npm run build' ;;
    ministock-mobile) run_job ministock-mobile ministock/mobile bash -c 'fvm flutter pub get && fvm flutter analyze && fvm flutter test' ;;
    ministock-stack) run_job ministock-stack . ministock_stack_job ;;
    agendasaas-stack) run_job agendasaas-stack . agendasaas_stack_job ;;
    web)        run_job web dentalturnos/web bash -c 'npm ci && npm test -- --watch=false && npm run build' ;;
    mobile)     run_job mobile dentalturnos/mobile bash -c 'fvm flutter pub get && fvm flutter analyze && fvm flutter test' ;;
    stack)      run_job stack . stack_job ;;
    repository) run_job repository . bash -c 'scripts/test/repo-modes.test.sh && ! git ls-files | grep -E "(^|/)\.env$"' ;;
    *) echo "Unknown job: $job" >&2; exit 2 ;;
  esac
done

echo
if [ ${#failed[@]} -eq 0 ]; then echo "All jobs passed: ${jobs[*]}"; else echo "Failed: ${failed[*]}"; exit 1; fi
