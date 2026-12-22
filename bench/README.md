# XJ-Core isolated bench builds

[H1.5](https://github.com/cooperdustin12/XJ-Core/issues/34) follows the [identity review](https://github.com/cooperdustin12/XJ-Core/issues/26#issuecomment-7931293506). Both boards stay disconnected during builds. The Android app, combined logger and OBD simulator are separate. These images provide no radio, storage logger or vehicle integration.

## Reproduce on Linux

Use a fresh private directory outside Git. The pinned [ESP-IDF release](https://github.com/espressif/esp-idf/releases/tag/v5.4.5) and its submodules supply the toolchain. Start in the repository root. Use a fresh output path for each clean validation. Preserve the logs privately.

```bash
set -e
umask 077
export H="$HOME/xj-h15"
export IDF_TOOLS_PATH="$H/tools" XJ_OUT="$H/out"
mkdir -p "$H"
git clone --depth 1 --branch v5.4.5 --recursive --shallow-submodules https://github.com/espressif/esp-idf.git "$H/idf"
test "$(git -C "$H/idf" rev-parse HEAD)" = 5e2c8faca4791cfcd64457a26109ab64b2c7dfc4
"$H/idf/install.sh" esp32s3
"$IDF_TOOLS_PATH"/python_env/*/bin/pip install ninja
. "$H/idf/export.sh"
bash scripts/gps-test.sh
g++ -std=c++17 -Wall -Wextra -Werror -fsanitize=address,undefined tests/bench.cpp -o "$H/test"
"$H/test"
bash scripts/bench-build.sh
```

Keep each image with its own bootloader, partition table and generated flash arguments. The two directories use identical filenames. Check hashes and selected source before use. Single factory partition, no OTA or rollback slot. Native USB Serial/JTAG is the primary console. Reserve GPIO19/20 for [USB](https://docs.espressif.com/projects/esp-idf/en/v5.4.1/esp32s3/api-guides/usb-serial-jtag-console.html) and GPIO26–37 for [flash and octal memory](https://docs.espressif.com/projects/esp-idf/en/v5.4/esp32s3/api-reference/peripherals/gpio.html).

## Review package verification

Run bash scripts/bench-test.sh for the sanitizer and output guard checks. Use a new absolute XJ_OUT with an existing parent outside the checkout. The build validates both ESP32-S3 image headers, the app label, flash map, factory partition, SPIRAM and console configuration. SHA256SUMS covers bootloader, partition table, flash_args, flasher_args.json, sdkconfig, app and ELF. Compare against the reviewed digest below before considering a trial. Never regenerate a manifest to resolve a mismatch. Fresh rebuilds require new review.

2026-12-21 review outputs under ~/xj-h15/review-out, heartbeat 168128 bytes and GPS 213584 bytes. Run from the checkout with XJ_OUT set to this directory.

```bash
python3 scripts/bench-package.py "$XJ_OUT/heartbeat" heartbeat ced58d17668b90b3d551b30c3fa292c80c2948f1f02915db2d894c5fab345fb8
python3 scripts/bench-package.py "$XJ_OUT/gps" gps f99f06e1229e40c6e394b975b8303bd2adf82917b38ba4602b5de15bafa5e969
```

## Board A trial proposal only

1. Obtain explicit live approval for A alone. Keep B unplugged as the spare. No GPS, SD, OBD or Jeep. Check both labels and compare USB inventory before and after connecting the proven native socket with BOOT held. Release BOOT and verify a single fresh Espressif 303a:1001 port, access and private chip identity. Never rely on a cached tty number or the duplicated CP210x names. If private identity evidence is unavailable, re-establish the labeled baseline before any write.
2. Check ROM security information, chip revision, flash size and download restrictions. Stop on ambiguity, security features, access failures or inconsistent results. With backup consent, read the complete 8 MiB twice into private restricted files outside Git. Compare lengths and SHA-256 digests. Keep the matching backup, identity mapping and tool versions locally. Stop if recovery is uncertain.
3. Obtain specific write approval after backup review. Recheck identity and use only the approved heartbeat build and its generated offsets. Verify bytes written, reset, rediscover native USB and monitor locally. Require at least ten consecutive increasing heartbeats two seconds apart, 8388608 PSRAM bytes, a passing 16 KiB two-pattern sample and no reset loop. Repeat after a cold restart. This sample cannot qualify the entire memory.
4. On failure stop, disconnect and retain private logs. Re-enter ROM with BOOT during reconnection only when authorized. Recheck identity and security. Restore only a matching verified backup under separate recovery approval. No blind erase, fuse changes, UART bridge reprogramming or substitution of B.
5. Review results before any GPS image or wiring. A failed two UART ROM handshakes. B's UART data path remains untested. Neither is required for the native console.

## GPS proposal for review only

The [7SEMI DC-10123 listing](https://7semi.com/7semi-esp32-s3-dev-boardc-1-n8r8-wifi-bluetooth-dual-usb-c-rgb-led/) describes WROOM-1 N8R8, consistent with the reported memory and shield. The photos show a 17 marking and empty header holes. Exact PCB revision and pad routing are unverified. Confirm the actual receiver model, levels, supply and a secure contact method before wiring. Do not infer pin positions from a different DevKit.

| Signal | Proposed role |
|---|---|
| Receiver TX | Board A GPIO17, UART1 RX only, 9600 8N1, pending verification |
| Receiver GND | Common ground after review |
| Receiver supply | Undecided pending electrical review |
| RX, PPS, SD, OBD | Leave disconnected |

The GPS image reports byte counts, accepted fixes, repeats or older timestamps, errors and live status once per second. GP/GN RMC uses the legacy coordinate and date helpers. Only a strictly newer valid UTC second refreshes the three-second monotonic deadline. A receiver clock rollback requires investigation and a restart. A fresh arrival does not prove absolute UTC accuracy. Status never includes coordinates. Check silence, traffic without fixes, valid progression, stopped input and recovery before considering BLE. Future BLE notifications should carry sequence, observation time, fix state and age so Android can reject stale data. Compare synchronized phone and receiver measurements before choosing a source. No BLE service is enabled here.

## SD-only follow-up

The legacy logger flushes and syncs the header and each row. Mount failure leaves the initialized SPI bus. Open failure leaves the mount active. Header failure also leaves the file open. A write failure calls fclose without checking its result. UART setup can abort after opening the file. There is no orderly stop, UART release, unmount or bus teardown.

Test a separate storage-only target with synthetic numbered rows and a spare card after approval. Never autoformat. Track resource acquisition, stop intake on the first error, attempt flush, sync, close, unmount and bus release in order where applicable, and record every failure. Only signal safe removal after successful cleanup. Inject failed mount, exhausted filenames, open, header, short write, full media, sync, close and unmount errors. Verify one release per acquired resource, no further writes after failure, a new file after restart and unchanged earlier files. Keep power-loss testing separate.
