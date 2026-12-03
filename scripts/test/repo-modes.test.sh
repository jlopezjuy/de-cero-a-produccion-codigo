#!/usr/bin/env bash
# Every tracked file that starts with a shebang must be stored as executable (mode 100755) in Git,
# otherwise `./mvnw` and `scripts/*.sh` fail after a clone. Checks the index, not the working tree:
# some filesystems (exFAT, NTFS) report their own modes.
set -u
root="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$root" || exit 1
failures=0
count=0
while IFS= read -r -d '' file; do
  [ "$(head -c 2 "$file" 2> /dev/null)" = "#!" ] || continue
  count=$((count + 1))
  mode="$(git ls-files -s -- "$file" | cut -d' ' -f1)"
  if [ "$mode" != "100755" ]; then
    printf 'not ok - %s is stored as %s, expected 100755\n' "$file" "$mode"
    failures=$((failures + 1))
  fi
done < <(git ls-files -z)
[ "$count" -gt 0 ] || { echo "not ok - found no scripts to check"; exit 1; }
[ "$failures" -eq 0 ] && echo "ok - $count scripts are stored as executable" || { echo "$failures file(s) are not executable"; exit 1; }
