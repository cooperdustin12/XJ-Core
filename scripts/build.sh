#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/../firmware"
command -v idf.py >/dev/null || { echo 'Activate ESP-IDF 5.4.x first.' >&2; exit 1; }
idf.py --version
idf.py -DIDF_TARGET=esp32s3 build
