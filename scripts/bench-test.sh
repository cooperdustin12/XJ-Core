#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
g++ -std=c++17 -Wall -Wextra -Werror -fsanitize=address,undefined -fno-sanitize-recover=all tests/bench.cpp -o "$tmp/test"
"$tmp/test"
ln -s "$PWD" "$tmp/link"
for dest in relative "$tmp" "$PWD" "$tmp/link/child"; do
    if XJ_OUT="$dest" bash scripts/bench-build.sh >"$tmp/log" 2>&1; then exit 1; fi
    [[ ! -e child ]]
done
echo "PASS output guards"
