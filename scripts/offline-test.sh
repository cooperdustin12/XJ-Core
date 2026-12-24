#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
trap 'echo "FAIL offline checks at line $LINENO" >&2' ERR
for test in replay storage; do
    g++ -std=c++17 -Wall -Wextra -Werror -fsanitize=address,undefined \
        -fno-sanitize-recover=all "tests/offline/$test.cpp" -o "$tmp/$test"
done
javac --release 11 -d "$tmp" telemetry/java/dev/xjcore/trail/telemetry/*.java tests/offline/*.java
"$tmp/replay" | java -ea -cp "$tmp" dev.xjcore.trail.telemetry.ConsumerTest
"$tmp/storage"
echo "PASS offline suite"
