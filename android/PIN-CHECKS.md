# XJ Drive 0.10.5 • Pin actions

Explore → Drop pin selects the center of the map. Holding a map location selects that point. Share opens Android's chooser. Copy places decimal latitude and longitude on the clipboard. Show QR displays a Google Maps link. The QR can be generated offline. Opening the link may require service. Name pin saves the place to Favorites. Renaming a favorite replaces its old saved entry.

Drive → Share acts on the selected destination. Hold a different point in Drive and choose Share to send that point without changing the destination. Sending requires an explicit choice of recipient in the receiving app. Only share locations with intended recipients.

## Run the checks

With the generated assets installed, run `./gradlew :app:testDebugUnitTest --tests dev.xjcore.trail.PinButtonsTest` from android. Tests use synthetic locations and Android API 35 via Robolectric. They check intent dispatch and simulated controls. They cannot verify physical touch targets, vendor share sheets, radio reception, or actual message delivery.

## Release checks on hardware

- With GPS disabled, pan away from the default center. Drop a pin, copy coordinates, and compare against the share draft and QR on a second phone. Cancel the share and check that the pin remains selected.
- Save and rename a pin. Rotate the device, relaunch, and reopen it from Saved. Confirm that Drive uses that pin. Check blank names, large fonts, landscape and split screen.
- Try the Drive long press while another destination is selected. Cancel the chooser and confirm the original destination still appears.
- Test GPS permissions, area download and removal, ride selection and exports using disposable test data. Check file picker cancellation, audio interruptions and locked-screen recording. Avoid real emergency calls or sending messages during tests.
