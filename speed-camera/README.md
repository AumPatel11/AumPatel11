# Speed Alert

Android app that speaks a warning before New Zealand's fixed, average speed and red light cameras.

## Build

Needs JDK 17+, the Android SDK (platform 35) and Gradle 8.14.

    gradle :core:test :app:assembleDebug

The APK is written to `app/build/outputs/apk/debug/`.

## Camera data

`app/src/main/assets/cameras.json` comes from NZ Transport Agency Waka Kotahi (list updated 1 October 2026,
average speed PDF October 2026). To rebuild it, copy NZTA's fixed camera page into a text file and run
`python3 tools/build_cameras.py list.txt app/src/main/assets/cameras.json`. Zone data is in that script.

## Limits

- Mobile cameras and police are not covered.
- NZTA gives no facing direction for spot cameras, so some warnings may not apply to your side of the road.
- Alert logic is tested with simulated drives only.
