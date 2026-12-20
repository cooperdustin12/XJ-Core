# Field compass · XJ Drive Local 0.14.0 (56)

Open Menu → Instruments → Compass. The dial opens first. Magnetic mode works without GPS or location permission. Tap Use true north for a local Android geomagnetic declination estimate using a recent phone fix. The dial reverts visibly to MAGNETIC when permission or fix quality is insufficient. A fresh fix here means at most six seconds old and reported horizontal accuracy within 25 m. True north accuracy depends on the phone's model data and local magnetic conditions.

## Reading the dial

- The fixed amber triangle marks the pointing axis. Hold the screen face up and aim the top of the displayed page. Near vertical, the axis becomes the rear camera direction. No camera access is used. Follow the axis label, especially in landscape or on a tilted mount.
- Lock bearing stores the current magnetic heading for this Instruments session, including ordinary display rotations. The mint dot and left/right text show the shortest turn back. Switching north reference applies the same correction to both headings. Clear bearing releases it. This lock is local to the current magnetic environment.
- Sensor check shows the source, field strength and estimated heading error when supplied. GPS course in true mode needs movement and a reliable fix. Course describes travel direction. The phone can point elsewhere.
- Dashboard uses a magnetic phone heading marked MAG TOP or MAG REAR when GPS course is absent. A valid GPS course takes priority. Trail traces, map north, route instructions and the Sky satellite diagram remain independent. Motion uses the shared phone heading. Its tilt zero only changes tilt.

## Engineering audit

The previous Motion readout used natural-device azimuth, discarded upright poses and collapsed missing inputs into a generic warning. Dashboard course required a recording and movement. Both paths can leave an apparently broken compass on a stationary or mounted phone.

The new foreground sensor listener prefers Android TYPE_ROTATION_VECTOR, excluding the drifting game vector. Fallback uses gravity (or filtered acceleration) and magnetic field. Display top is selected from east/north axis projections for all four display rotations. A horizontal projection below 0.48 switches to rear-facing minus Z. Above 0.66 it returns to screen top. The filter smooths shortest angular differences across 359°/0° and resets on source, pose, display or freshness changes.

Samples expire after 1.2 s. Fallback inputs must be within 300 ms. Field magnitudes outside 20–75 μT, low magnetic accuracy and reported rotation-vector uncertainty over 35° suppress readings. These are conservative application thresholds, not a calibration certificate. A plausible-strength distorted field can still give a wrong heading. Readings are kept in memory. Existing recording and export behavior is unchanged.

## Verification

Use the existing build 55 data and Gradle fixture setup. Run :app:assembleDebug, :app:testDebugUnitTest, python checks/compass_hud.py and python checks/hud_controls.py. CompassTest exercises synthetic orientations, stale and unreliable data, fallback, wrap and dial drawing. The dial PNG is a simulated 327° magnetic heading with a 42° lock.

On a parked phone compare against a known direction outdoors, away from steel and magnetic accessories. Check four quarter turns, a slow turn through north, landscape in both directions and the upright rear-camera transition. Lock a bearing and return to it. Check true north with location denied, enabled and then disabled. Repeat in the parked mount and compare with the outdoor baseline. Record the axis, source, field strength, error indication and observed discrepancy without coordinates. Never rely on this instrument alone for navigation.
