#!/usr/bin/env bash
set -eu
grep -E '^(PRETTY_NAME|VERSION_CODENAME|UBUNTU_CODENAME)=' /etc/os-release || true
uname -m
python3 --version
git --version
python3 -c 'import venv,ensurepip' || echo 'Check python3-venv package'
printf 'Stable serial device names (no ports opened)\n'
for dev in /dev/serial/by-id/*; do
  [ -e "$dev" ] || continue
  printf '%s -> %s ' "$dev" "$(readlink -f "$dev")"
  stat -Lc '%G %A' "$dev"
done
