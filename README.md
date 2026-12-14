# AyudaPy Android

Android client for [ayudapy.org](https://ayudapy.org), displaying community help requests on an interactive map in Paraguay.

> This repository is a fork of [gitlab.com/rubenlop88/ayudapy](https://gitlab.com/rubenlop88/ayudapy) (originally created by Rubén López, Manuel Espinola, and Manuel Núñez).

## Features

- Interactive **OpenStreetMap** map (`osmdroid`) with marker clustering and no API key required
- Shows help requests from the last 6 months inside the visible map area, centered on Asunción by default
- Detailed request view with contact phone, directions, sharing, favorites (*Mis Pendientes*), and completed status stored locally with Room
- In-app web view for submitting requests, FAQs, and legal info from `ayudapy.org`

## Changes in This Fork

- Upgraded build toolchain to Gradle 9, Android Gradle Plugin 9, KSP, and current AndroidX / Room / Retrofit / Moshi dependencies
- Removed shut-down Fabric Crashlytics, JCenter, and `kotlin-android-extensions` dependencies
- Migrated layouts to ViewBinding and replaced `SwipeRevealLayout` with AndroidX `ItemTouchHelper`
- Replaced Google Maps with OpenStreetMap (`osmdroid`) and screen-space marker clustering
- Filtered map requests to the last 6 months

## Requirements

- Android Studio (with JDK 17+ / bundled JBR)
- Android SDK 37.2 (`compileSdk 37.2`, `minSdk 24`, `targetSdk 36`)

## Running the Project

### Android Studio
1. Clone this repository and open it in Android Studio.
2. Let Gradle sync complete.
3. Select an emulator or connected Android device and click **Run** (`app`).

### Command Line
```bash
./gradlew :app:assembleDebug
# or install directly on a connected device/emulator:
./gradlew :app:installDebug
```

## License

MIT License — see [LICENSE](LICENSE) for details.
