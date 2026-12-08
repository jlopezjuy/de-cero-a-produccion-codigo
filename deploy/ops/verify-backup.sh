#!/usr/bin/env bash
# Proves that a backup can be restored: decrypts it and loads it into a throwaway database on YOUR machine.
# Production is not touched. A backup that was never restored is only a hope.
#   deploy/ops/verify-backup.sh ~/dentalturnos-backup.key ~/dentalturnos-backups/dentalturnos-....dump.age
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=age.sh
. "$here/age.sh"
key="${1:?usage: verify-backup.sh key backup.dump.age}"
backup="${2:?usage: verify-backup.sh key backup.dump.age}"
[ -s "$key" ] && [ -s "$backup" ] || { echo "no such key or backup" >&2; exit 1; }
age_image
db="dentalturnos-verify-$$"
trap 'docker rm -f "$db" > /dev/null 2>&1 || true' EXIT
# No published port and no volume: the data disappears with the container.
docker run -d --name "$db" -e POSTGRES_PASSWORD=throwaway -e POSTGRES_DB=verify postgres:18.6 > /dev/null
# Over TCP: while the image initializes, its temporary server only listens on the socket.
for _ in $(seq 1 60); do docker exec "$db" pg_isready -h 127.0.0.1 -U postgres -d verify > /dev/null 2>&1 && break; sleep 1; done
key_abs="$(cd "$(dirname "$key")" && pwd)/$(basename "$key")"
docker run --rm -i -v "$key_abs:/key:ro" "$AGE_IMAGE" age -d -i /key < "$backup" |
  docker exec -i "$db" pg_restore -h 127.0.0.1 -U postgres -d verify --no-owner --exit-on-error
for table in patient appointment databasechangelog; do
  echo "$table: $(docker exec "$db" psql -h 127.0.0.1 -U postgres -d verify -tAc "select count(*) from $table")"
done
echo "The backup restores."
