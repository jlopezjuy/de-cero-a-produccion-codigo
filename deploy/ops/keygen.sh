#!/usr/bin/env bash
# Creates the backup key pair, once, on YOUR machine and outside the repository.
#   deploy/ops/keygen.sh ~/dentalturnos-backup.key
# KEY is private: without it no backup can be read, and whoever has it can read them all. Keep a second copy
# somewhere safe (a password manager). KEY.pub is public: it is the only thing the server gets.
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
# shellcheck source=age.sh
. "$here/age.sh"
key="${1:?usage: keygen.sh path/to/backup.key}"
[ ! -e "$key" ] || { echo "$key already exists; not overwriting it." >&2; exit 1; }
age_image
umask 077
# A classic X25519 key: the server's age (Ubuntu 24.04 ships 1.1) cannot use the newer post-quantum default.
docker run --rm "$AGE_IMAGE" age-keygen -pq=false > "$key" 2> /dev/null
docker run --rm -i "$AGE_IMAGE" age-keygen -y < "$key" > "$key.pub"
echo "Private key: $key (never copy it to the server)"
echo "Public key:  $key.pub"
