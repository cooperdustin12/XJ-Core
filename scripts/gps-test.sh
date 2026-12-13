#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
g++ -std=c++17 -Wall -Wextra -Werror tests/gps.cpp -o "$tmp/gps"
"$tmp/gps" "$tmp/synthetic.csv"
cat "$tmp/synthetic.csv"
