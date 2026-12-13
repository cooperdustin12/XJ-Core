# XJ Horizon 0.4.0 • Android bench preview

Independent package dev.xjcore.trail.horizon. Existing Motion Lab history stays in that app. Use a consistent locally controlled Android signing key for future updates.

Start a trail with location enabled. The horizon follows phone axes, independent of UI rotation. Raise the physical top for positive pitch, lower the right edge for positive roll. On level ground with the screen facing upward and phone top pointing forward, use Zero mount and hold still for five seconds. The baseline estimates gyro bias. Mount zero projects the top axis onto the level plane for this recording only. Repeat after remounting. Upright windshield mounts are unsupported.

The filter rotates the estimated up vector with inverse incremental gyro quaternions and corrects toward measured gravity when acceleration magnitude is close to normal. It cannot distinguish sustained acceleration from gravity. Dynamic readings, near-vertical roll and impacts are unreliable. No heading, rollover warning or driving safety function. Check while parked.

The session ZIP contains motion.csv plus track.gpx when fixes exist. Keep coordinates private. Sensor timestamps are monotonic nanoseconds. Interactive/noninteractive and keyguard snapshots are recorded on start, screen broadcasts and user present. These events do not guarantee detection of every lock transition. Compare timestamp gaps per sensor. Bias and mount_up events preserve calibration. Raw motion data is unchanged.

Run checks/TiltCheck.kt with Track.kt and Tilt.kt for synthetic checks. Its optional private Test 011 CSV argument checks up/down polarity at twelve selected rest intervals. Do not commit field recordings.
