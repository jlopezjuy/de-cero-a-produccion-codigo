#!/usr/bin/env bash
# Checks a running MiniStock stack from the outside. Exit code 0 only if every check passes.
# Every check must be able to fail when the stack is down: a check that passes on nothing proves nothing.
# Usage: ministock/deploy/smoke.sh        (reads ministock/deploy/.env)
set -uo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# Like Compose, a variable already in the environment wins over the file: `DEMO_DATA=true deploy/smoke.sh`.
preset_demo="${DEMO_DATA:-}"
set -a
# shellcheck disable=SC1091
[ -f "$here/.env" ] && . "$here/.env"
set +a
[ -z "$preset_demo" ] || DEMO_DATA="$preset_demo"
API="http://127.0.0.1:${API_PORT:-8090}"
WEB="http://127.0.0.1:${WEB_PORT:-8091}"
compose() { docker compose -f "$here/compose.yaml" "$@"; }
failed=0

check() { # name, function, args...
  local name="$1"; shift
  if "$@" > /dev/null 2>&1; then printf 'PASS  %s\n' "$name"; else printf 'FAIL  %s\n' "$name"; failed=$((failed + 1)); fi
}
http_status() { curl -s -o /dev/null -w '%{http_code}' --max-time 10 "$@"; }
status_is() { [ "$(http_status "${@:2}")" = "$1" ]; } # code, curl args...
body_has() { curl -s --max-time 10 "$2" | grep -q "$1"; } # text, url
auth_status() { # user, password -> HTTP status of the login request
  http_status -X POST "$WEB/api/authenticate" -H 'Content-Type: application/json' -d "{\"username\":\"$1\",\"password\":\"$2\"}"
}
login() { # user, password -> token on stdout (empty on failure)
  curl -s --max-time 10 -X POST "$WEB/api/authenticate" -H 'Content-Type: application/json' \
    -d "{\"username\":\"$1\",\"password\":\"$2\"}" | sed -n 's/.*"id_token":"\([^"]*\)".*/\1/p'
}
# Rejected means: the API answered with an error status (4xx or 5xx) and no token came back. "Nobody answered" (000) is not a rejection.
rejects() { local s; s="$(auth_status "$1" "$2")"; [ "$s" -ge 400 ] 2> /dev/null && [ "$s" -lt 600 ] && [ -z "$(login "$1" "$2")" ]; }
accepts() { [ -n "$(login "$1" "$2")" ]; }
runs_as_non_root() { # service
  local uid; uid="$(compose exec -T "$1" id -u 2> /dev/null | tr -d '\r\n')"
  [[ "$uid" =~ ^[0-9]+$ ]] && [ "$uid" != 0 ]
}
database_is_private() {
  # Reads the container's own port bindings: the output format of "compose port" differs between Compose versions.
  local id; id="$(compose ps -q db 2> /dev/null)"
  [ -n "$id" ] && [ "$(docker inspect --format '{{.State.Running}}' "$id" 2> /dev/null)" = true ] \
    && [ -z "$(docker inspect --format '{{range $p, $b := .NetworkSettings.Ports}}{{range $b}}{{.HostPort}}{{end}}{{end}}' "$id" 2> /dev/null)" ]
}
get_status() { http_status -H "Authorization: Bearer $1" "$WEB$2"; } # token, path
json() { python3 -c "import sys,json; d=json.load(sys.stdin); print($1)"; } # python expression over d
product_field() { # token, sku, expression over p -> value
  curl -s --max-time 10 -H "Authorization: Bearer $1" "$WEB/api/products?sku.equals=$2" | json "(lambda p: $3)(d[0])"
}
checkout_status() { # token, product id, quantity
  http_status -X POST "$WEB/api/sales/checkout" -H "Authorization: Bearer $1" -H 'Content-Type: application/json' \
    -d "{\"paymentMethod\":\"CASH\",\"items\":[{\"productId\":$2,\"quantity\":$3}]}"
}
# A real sale through the production images: 201, and the stock went down by exactly what was sold.
a_sale_takes_stock_off() { # token
  local id before after
  id="$(product_field "$1" CUA-1 "p['id']")"; before="$(product_field "$1" CUA-1 "p['stock']")"
  [ "$(checkout_status "$1" "$id" 2)" = 201 ] || return 1
  after="$(product_field "$1" CUA-1 "p['stock']")"
  [ "$after" -eq $((before - 2)) ]
}
# Asking for more than there is must be refused with 409 and leave the stock alone.
a_sale_without_stock_is_refused() { # token
  local id before
  id="$(product_field "$1" CUA-1 "p['id']")"; before="$(product_field "$1" CUA-1 "p['stock']")"
  [ "$(checkout_status "$1" "$id" 100000)" = 409 ] && [ "$(product_field "$1" CUA-1 "p['stock']")" -eq "$before" ]
}

check "web serves the Angular app"                  body_has '<app-root' "$WEB/"
check "web falls back to index.html on a deep link" body_has '<app-root' "$WEB/mostrador"
check "api health is UP"                            body_has '"status":"UP"' "$API/management/health"
check "api answers through the web proxy"           status_is 401 "$WEB/api/account"
check "default admin/admin is rejected"             rejects admin admin
check "default user/user is rejected"               rejects user user
check "admin logs in with ADMIN_PASSWORD"           accepts admin "${ADMIN_PASSWORD:-missing}"
check "the database is not published to the host"   database_is_private
check "api runs as a non-root user"                 runs_as_non_root api
check "web runs as a non-root user"                 runs_as_non_root web

if [ "${DEMO_DATA:-false}" = "true" ]; then
  seller_token="$(login "${SELLER_LOGIN:-vendedordemo}" "${SELLER_PASSWORD:-missing}")"
  admin_token="$(login admin "${ADMIN_PASSWORD:-missing}")"
  check "demo seller logs in"                       test -n "$seller_token"
  check "seller can read the catalogue"             test "$(get_status "$seller_token" /api/products)" = 200
  check "seller cannot read the reports"            test "$(get_status "$seller_token" /api/reports/low-stock)" = 403
  check "admin sees the low-stock product"          test "$(curl -s --max-time 10 -H "Authorization: Bearer $admin_token" "$WEB/api/reports/low-stock" | grep -c 'REG-1')" -ge 1
  check "a sale takes exactly its stock off"        a_sale_takes_stock_off "$seller_token"
  check "a sale without stock is refused (409)"     a_sale_without_stock_is_refused "$seller_token"
fi

echo
if [ "$failed" -eq 0 ]; then echo "All checks passed."; else echo "$failed check(s) failed."; fi
exit "$failed"
