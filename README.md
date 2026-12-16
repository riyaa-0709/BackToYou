# FindIt: Lost and Found Android App

Native Android app (Java, SQLite) to report, search and match lost and found items.
Course: AIC301A Basics of Operating Systems, Assignment 1 Part 2.

Authors: Ganesh S (24ETAI410301), Aman Tebriwal (24ETAI410401)

## Features
- Report lost or found items with category, place, date, contact and optional photo
- Search and All / Lost / Found filter
- Rule-based match suggestions (category 40, shared title words 20 each up to 40, shared place 20; shown at 60+)
- Call or email via Intents, share a report, mark returned, delete
- Fully offline, local SQLite database

## Build
1. JDK 17 and Android SDK (platform 36). Create `local.properties` with `sdk.dir=<path to SDK>`.
2. `./gradlew assembleDebug`
3. APK: `app/build/outputs/apk/debug/app-debug.apk` (also in `docs/FindIt-debug.apk`)

Report and presentation are in `docs/`.
