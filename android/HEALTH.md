# XJ Drive Preview 0.11.5

## Before service

Save diagnostic evidence before clearing any codes or disconnecting power. If the check-engine light flashes, the engine shakes hard or temperature rises, stop safely and arrange service. Skip the idle test if operation is unsafe. No test requires driving.

In Menu → Vehicle health, add a note with mileage, symptoms, phone mount, temperature, gear and accessory load. For an idle test, park outdoors on level ground in Park with the parking brake applied. Secure the phone rigidly away from the shifter. Select Record phone baseline or retest, choose the mount profile, then tap Record 30 s. Leave this screen visible. The app saves a completed run to history. Rotation above the motion threshold cancels it. The existing engine-off quiet reference is a separate calibration.

## Read-only OBDLink EX capture on DragonOS

From the repository root, with the EX connected and the Jeep powered, identify its USB serial device. Only select your adapter. Adjust the example port and baud for your adapter.

```sh
python3 -m venv .venv
.venv/bin/python -m pip install -r requirements.txt
ls -l /dev/serial/by-id/
.venv/bin/python backend/diagnostics/xjcore.py --port /dev/ttyUSB0 --baud 115200 --ex --seconds 30
```

The logger requests stored and pending codes once at the start. It polls supported signals in turn. Keep session.jsonl and samples.csv on your computer for raw timestamps and responses. Transfer health.json from the new XJ folder to your phone and select Import OBD report. Only import your own unedited reports. No live phone connection or direct ChatGPT access is provided. The simulator and demo reports are excluded. Missing replies remain unavailable. P0300 and P0301–P0306 are reported trouble codes. They do not provide per-cylinder event counts or prove an ignition fault.

## After service

Note one change at a time. Repeat the same conditions and open the newer record → Compare with earlier test. Comparisons use the same source and, for phone tests, the same mount label. Check coolant, load and gear manually. Graphs align by relative sample order within each signal. Gray is earlier and amber is later. Mean and population SD describe each sample set. Changes alone establish no cause. Phone values are overlapping three-second acceleration RMS and peak angular speed windows. The JSON history export includes notes, samples and codes. Treat that file as private. Import accepts individual logger reports only, up to 500,000 characters.

## WV off-road directory

Field guide → Off-road lists 13 Hatfield-McCoy systems with operator markers, four additional parks including seasonal or paused listings, and one guided tour provider. Directory entries show possible vehicle categories at system level. Operator rules, current conditions and individual route symbols govern access. External links need service. The separate forest road layer and earlier historical linework are distinct from current park maps.

Operator references reviewed December 18, 2026

- https://trailsheaven.com/plan-your-trip/choose-a-trail/
- https://trailsheaven.com/plan-your-trip/choose-a-trail/indian-ridge/
- https://aotwv.com/faq/
- https://thegoodeveningranch.com/
- https://mountwoodpark.org/atv-park/
- https://burningrockwv.com/
- https://www.newriveratv.com/
