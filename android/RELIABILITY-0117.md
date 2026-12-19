# XJ Drive Preview 0.11.7 • Android build 46

Trails and Live now offer Review recording. The newest start time is listed first. Review uses GPS records between the first and last fix only. The map preserves gaps over 15 s as breaks. Route preview is limited to 100,000 points. The picker reports raw distance, which includes drift. Exports contain precise locations. Keep ride data out of Git.

The foreground service checks the age of accepted fixes every two seconds when scheduled. A fix older than six seconds or horizontal accuracy above 25 m degrades status. Over 15 seconds without a fix triggers interrupted status. After 30 seconds the service requests updates again on the same listener, at most once per minute. This cannot wake a suspended process or guarantee recovery. Disabling GPS explicitly still stops the session. No new permissions.

Rotation labels use three-second gyro windows. High accumulated rotation can result from vehicle turns as well as handling. The rate shown is the accelerometer callback rate. The existing Vehicle screen remains experimental. No ignition labels are inferred from this ride.

Diagnostic ZIPs retain raw motion and GPS. Ten-second motion-windows.csv summaries are experimental. They use elapsed time from start and approximate UTC to match GPS. Missing windows are not interpolated. RMS and peak readings depend on mounting, sampling and speed. They are unsuitable as trail difficulty or safety ratings.

For field validation, start parked outdoors, acquire a fix and record with each screen locked. Compare the notification and Live status after waking. Stop and use Review recording to check internal gaps. Export each selected ride. Verify that a saved pin and prior recording survive the update.
