#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../bench"
: "${XJ_OUT:?set XJ_OUT to an absolute private directory outside the checkout}"
[[ "$XJ_OUT" = /* ]]
umask 077
repo=$(realpath ..)
XJ_OUT=$(realpath -m -- "$XJ_OUT")
case "$XJ_OUT/" in "$repo/"*) echo "Output inside checkout" >&2; exit 2;; esac
mkdir -- "$XJ_OUT"
export IDF_TARGET=esp32s3
for mode in heartbeat gps; do
    build="$XJ_OUT/$mode"
    mkdir -p "$build"
    gps=OFF
    if [[ $mode = gps ]]; then gps=ON; fi
    idf.py -B "$build" -D SDKCONFIG="$build/sdkconfig" -D XJ_GPS="$gps" -D PROJECT_VER="H1.5-$mode" reconfigure
    ninja -C "$build" -j2
    grep -aq "H1.5-$mode" "$build/xj_bench.bin"
    grep -q "main/$mode.cpp" "$build/compile_commands.json"
    for key in IDF_TARGET_ESP32S3 ESP_CONSOLE_USB_SERIAL_JTAG ESPTOOLPY_FLASHSIZE_8MB SPIRAM_MODE_OCT PARTITION_TABLE_SINGLE_APP; do
        grep -qx "CONFIG_${key}=y" "$build/sdkconfig"
    done
    python3 ../scripts/bench-package.py "$build" "$mode"
    (cd "$build" && wc -c xj_bench.{elf,bin} && sha256sum xj_bench.{elf,bin})
done
