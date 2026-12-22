# XJ1 diagnostics

This branch adds a transport-neutral domain to the Local 0.14.0 (56) source tree. AndroidTelemetry.create() supplies elapsedRealtime and UTC. Connect a new transport for each session, declare SIMULATION or EXTERNAL_GPS at the trusted boundary and pass ordered ASCII chunks to its receiver. The transport owner must release the old connection. Late callbacks cannot affect a new session.

Only diagnosticPositionE7 exposes a defensive copy of a fresh candidate. Display the snapshot source with it. Phone availability selects PHONE or UNAVAILABLE. No external or simulated position reaches navigation, recordings or the HUD. No Bluetooth permissions, pairing, device installation, UI, version or signing changes.

Each LF-terminated XJ1 frame contains source gps, sequence, monotonic sender milliseconds, state, age milliseconds, RMC UTC and signed latitude/longitude E7. Require at most 160 characters per line and 4096 bytes per callback. Discard malformed lines to LF. Oversize callbacks disconnect. Reject future skew beyond 1 s and observations aged 3 s or more. This conservative policy assumes reasonably synchronized UTC. Expire on receiver monotonic time even during silence. A sender reset requires a new session.

Run the debug assembly and telemetry tests with the existing local asset set. Compare the shared Telemetry and TelemetryDomain Java sources against telemetry/java in the main-based PR for #34 before integrating changes. The Android app remains on its separate compass base.
