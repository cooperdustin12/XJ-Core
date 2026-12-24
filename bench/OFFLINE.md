# Offline GPS and storage acceptance

Run `bash scripts/offline-test.sh` with g++ 17 language support, Bash and a JDK supporting --release 11. The script builds into a temporary directory, uses ASan and UBSan, and pipes synthetic RMC replay through the bench parser into a JVM consumer with assertions enabled. No device, network or Android installation is required. Results report counts without coordinates.

## GPS contract

One XJ1 line has nine comma-separated ASCII fields in this order.

| Field | Constraint |
|---|---|
| Version, source | XJ1, gps |
| Sequence | Increasing integer per connection |
| Sender time | Nondecreasing monotonic milliseconds |
| Status | waiting, valid, no-fix, stale or invalid |
| Age | Milliseconds since the last accepted observation reached the sender |
| UTC | RMC observation in whole UTC seconds |
| Latitude, longitude | Signed degrees times 10,000,000, in that order |

Only valid messages carry the last four values. Others require four hyphens. Reject unsupported versions, invalid bounds, malformed times and reordered packets. The host adapter serializes synthetic samples only. Firmware console output remains coordinate-free.

Connect starts a new sequence. On Android, supply elapsedRealtime() at reception and every display query. Never subtract clocks from different devices. Age advances with receiver time and expires at 3000 ms. A repeated observation cannot refresh the deadline or reopen a fix after no-fix. Disconnect immediately clears the usable position. The production domain checks first-arrival UTC against an injected wall clock, rejects skew above one second into the future and age of three seconds or more, and expires using the greater of sender and wall-clock age plus local elapsed time. Bad phone time can reject good fixes. Each connection receives a distinct synchronized receiver. LF framing discards malformed or overlong lines through the next delimiter. Chunks above 4096 bytes terminate the session. Origin is assigned by the trusted caller. Neither source feeds navigation. The phone provider remains the only fallback if available.

bench/main/xj1.hpp serializes the firmware payload without logging it. The synthetic replay uses the same encoder and feeds individual bytes to the production domain. Mirror telemetry/java/dev/xjcore/trail/telemetry into the Android main source set only with a byte comparison against the Android PR. No BLE adapter or UI is enabled.

## Storage

The independent RAM-backed model injects failure at every acquisition, short write, flush, sync, close and unmount in a synthetic three-row session. It checks exact cleanup order and retention of incomplete files across simulated restarts. It models a new session after reset, not safe reuse of a failed mount. Real FAT behavior, physical media, power loss and legacy logger cleanup remain untested.

## Heartbeat startup audit

Reviewed ESP-IDF v5.4.5 at 5e2c8fa and the existing verified heartbeat configuration.

- components/esp_system/port/cpu_start.c calls esp_psram_init before app_main. The configured IGNORE_NOTFOUND path permits startup after a reported initialization failure. A stall before app_main cannot be diagnosed by its logging.
- components/freertos/app_startup.c emits the app_main marker. The existing application checks the expected capacity, samples 16 KiB with two patterns once, and repeats the result every two seconds. The sample is bounded in size and cannot qualify all memory.
- components/esp_vfs_console/vfs_console.c selects USB Serial/JTAG. In components/esp_driver_usb_serial_jtag/src/usb_serial_jtag_vfs.c the default transmitter drops output after its wait limit if the FIFO remains unavailable. USB enumeration alone cannot establish boot success. A silent console cannot prove boot failure.
- No alternate image is warranted while the electrical fault remains unresolved. It would use the same unverified path. No reflash proposed.

## Physical hold

With everything disconnected and unpowered, inspect the host socket, both plugs, cable and board connectors for debris, deformation, discoloration or damaged insulation. Keep suspect parts out of service. Require qualified assessment of the over-current fault and explicit clearance before another powered trial. Do not substitute the spare or defeat electrical protection.

Proposed only after clearance and separate operator authorization: use A alone on an independently checked protected setup, no peripherals, no buttons at power-up. Observe USB events and startup messages. Stop immediately on another electrical warning, heat or unstable enumeration. A loader prompt suggests download mode. A startup marker followed by an error narrows the failure to the app or initialization. Stable USB with no output remains inconclusive. Review independent boot evidence before changing firmware. Require ten uninterrupted two-second heartbeats, expected capacity and a passing sample, then repeat from a cold start before accepting runtime.
