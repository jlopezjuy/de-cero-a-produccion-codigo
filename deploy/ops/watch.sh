#!/usr/bin/env bash
# One health check of a deployed site, from OUTSIDE the server: a monitor that lives on the server dies with it.
# Schedule it every minute on another machine:
#   * * * * * ALERT_CMD='mail -s DentalTurnos you@example.com' /path/to/deploy/ops/watch.sh app.example.com
# It alerts once after FAILS consecutive failures and once more when the site recovers. The message arrives on the
# standard input of ALERT_CMD. Exit code: 0 healthy, 1 not healthy.
# Environment: ALERT_CMD (default: cat), FAILS (default 3), STATE_DIR, CURL_OPTS.
set -euo pipefail
domain="${1:?usage: watch.sh domain}"
fails_needed="${FAILS:-3}"
state="${STATE_DIR:-${XDG_STATE_HOME:-$HOME/.local/state}/dentalturnos-watch}/$domain"
mkdir -p "$state"
# shellcheck disable=SC2206 # word splitting of the option list is intended
curl_opts=(${CURL_OPTS:-})
notify() { printf '%s %s %s\n' "$1" "$domain" "$(date -u +%FT%TZ)" | sh -c "${ALERT_CMD:-cat}"; }

# The health endpoint includes the database: a login page that loads proves much less.
# -f: a 503 is a failure whatever its body says.
body="$(curl -sf --max-time 10 ${curl_opts[@]+"${curl_opts[@]}"} "https://$domain/management/health" || true)"
# Anonymous callers get no details, so there is exactly one "status" in the answer.
if grep -q '"status":"UP"' <<<"$body"; then
  if [ -e "$state/alerted" ]; then notify RECOVERED; fi
  rm -f "$state/failures" "$state/alerted"
  exit 0
fi
count=$(($(cat "$state/failures" 2> /dev/null || echo 0) + 1))
echo "$count" > "$state/failures"
if [ "$count" -ge "$fails_needed" ] && [ ! -e "$state/alerted" ]; then
  notify DOWN
  touch "$state/alerted"
fi
exit 1
