# Emergency Mode 0.10.6

Open SOS from the main navigation, Drive or Trails. The position screen runs independently of routing and the WV index. US 911 opens the dialer only. The app cannot dispatch help or confirm message delivery. Never place a test emergency call.

## Field checks on a spare or stationary phone

1. Finish and export any important recordings before updating. Check that saved trails open, Diag still records and HUD displays.
2. With location permission denied, open SOS. A new install should show no position. Check that sharing is disabled. Leave the dialer alone.
3. Outside with Wi-Fi and mobile data off, allow precise location. Compare decimal and DMS readouts with an independent reference. Check the UTC timestamp and accuracy. Show QR to a second device and compare the decoded map pin with the displayed coordinates. Snapshots are frozen at creation.
4. Set a return point, enable remembering and wait for another good fix. Disable location. Verify the fix is marked last known, sharing requires confirmation and setting a point is disabled. Reopen after process death with location still off. Disable remembering, reopen again and verify the separate return point remains while the cached position is gone.
5. Restore location. Try the hospital category and inspect the destination in Drive. Only the bundled region is indexed. Nearby uses direct distance, not road time. Listings may be missing, closed, inaccessible or incorrectly labeled.
6. On a familiar short walk, start recording, then open SOS and create a return trail while stationary. Check the reversed path and original recording separately. Finish recording and delete the test copy in Trails. Never follow a line across an obstacle.

## Constraints

A recent fix is at most 10 seconds old by elapsed device time. A reported accuracy radius over 25 m blocks pin creation and nearby search. These thresholds cannot guarantee positional accuracy. Stored fixes always reopen as last known. Return trails use at most the latest 100,000 recorded points and stop at timestamp reversals or intervals over 15 seconds. Short gaps, GPS jumps, unsafe terrain and road restrictions can still affect the path. Road planning remains experimental.

The optional last-good cache defaults off. Clearing it leaves explicitly saved points, app trip logs, return trails, clipboard, external drafts and exports independent. Keep real test locations out of Git.

Build with the assets described in DRIVE.md. RescueCheck.kt uses ZXing core 3.5.3 on the JVM classpath alongside the application classes. The check uses synthetic coordinates.

## Trusted contacts

Add up to three names and numbers under SOS. They stay in local preferences. Call opens the dialer. Text help opens a draft addressed to the selected contact. More provides a roadside message, practice draft, editing and removal. Check the recipient and body before sending. A contact must be able to receive texts for messaging to work.

Practice while stationary with someone who knows you are testing. Wait for a recent fix and select More → Send a test draft. Check that the draft begins with TEST ONLY and includes the link. Ask the recipient to open the link and confirm the pin. The link shares a single position with Google Maps when opened. The recipient may need internet. A QR encodes only the map URL, without time or accuracy. Share the text instead when those details matter.

When a fix is old or imprecise, review the warning and choose whether to include it. With no position, a trusted contact can still receive a draft without GPS. Add landmarks manually. Never interpret opening a draft as successful delivery.
