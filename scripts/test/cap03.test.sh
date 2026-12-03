#!/usr/bin/env bash
# Chapter 3 check: jdl/dentalturnos.jdl generates without warnings and the generated backend passes `mvnw verify`.
# Needs the chapter 1 tools and a running Docker daemon (Testcontainers). Takes a few minutes.
set -u
root="$(cd "$(dirname "$0")/../.." && pwd)"
jdl="$root/jdl/dentalturnos.jdl"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
failures=0

check() { # NAME CONDITION_EXIT_CODE [DETAIL]
  if [ "$2" -eq 0 ]; then printf 'ok - %s\n' "$1"; else printf 'not ok - %s %s\n' "$1" "${3:-}"; failures=$((failures + 1)); fi
}

[ -f "$jdl" ]; check "jdl/dentalturnos.jdl exists" $?
if [ "$failures" -eq 0 ]; then
  mkdir -p "$work/app" && cp "$jdl" "$work/app/" && cd "$work/app"
  jhipster jdl dentalturnos.jdl --skip-git > "$work/generate.log" 2>&1
  check "jhipster jdl exits 0" $? "(see output below)"
  warnings="$(grep -c 'WARNING!' "$work/generate.log")"
  [ "$warnings" -eq 0 ]; check "generation prints no warnings" $? "($warnings found)"
  entities="$(ls src/main/java/com/example/dentalturnos/domain/*.java 2> /dev/null | grep -Ev '/(User|Authority|AbstractAuditingEntity|package-info)\.java$' | xargs -n1 basename 2> /dev/null | tr '\n' ' ')"
  [ "$entities" = "Appointment.java AvailabilitySlot.java Dentist.java Office.java Patient.java Specialty.java " ]
  check "the six entities are generated" $? "(got: $entities)"
  ./mvnw -q verify > "$work/verify.log" 2>&1
  check "mvnw verify passes" $? "(last lines below)"
  [ "$failures" -eq 0 ] || { tail -30 "$work/generate.log"; tail -40 "$work/verify.log"; }
  for kind in surefire failsafe; do
    sed -nE 's/.*<testsuite [^>]*tests="([0-9]+)".*/\1/p' target/$kind-reports/TEST-*.xml 2> /dev/null \
      | awk -v k="$kind" '{ n += $1 } END { printf "# %s: %d tests\n", k, n }'
  done
fi

[ "$failures" -eq 0 ] && echo "all tests passed" || { echo "$failures test(s) failed"; exit 1; }
