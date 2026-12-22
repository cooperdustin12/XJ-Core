# Storage lifecycle validation

The combined logger owns SPI and UART. The shared Storage template owns the mount and file lifecycle. A failed acquisition releases earlier resources, a failed write/flush/sync stops further appends and the caller tears down input before closing and unmounting. Each release is attempted at most once. The owner attempts SPI release even on mount failure. Formatting stays disabled. Stop failure must never be interpreted as approval for removal.

bash scripts/offline-test.sh injects thirteen failures through the production template, checks release order, stops duplicate cleanup, and simulates restarting on fresh files. Additional tests drive the real CSV header and RMC row path. GPS tests also cover /dev/full. The media adapter, card removal, power loss and actual FAT recovery still require independent hardware validation. The production loop has no operator stop control or automatic restart.

2026-12-21. ESP-IDF 5.4.5 esp32s3, external SDKCONFIG and build directory, idf.py reconfigure with COMPONENTS=main followed by ninja -j1. Combined logger compiled to 323504 bytes. Host regressions passed including the existing four Python and seven simulated OBD cases. Build only, no card or hardware access. The electrical hold remains active.
