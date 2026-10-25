# VulnFollowUp

Internal platform to manage and prioritise vulnerabilities. Intermodular project, 2nd year DAM (2026-2027).

> Work in progress. This README will be completed during the project.

## Description

## Architecture

## Requirements

For the Android C01 skeleton: Android Studio, Android SDK Platform 37 and the configured JDK 25 Gradle toolchain. A device or emulator running API 26 or higher is required to run the app. The recorded device tests used API 37.

## Installation

### Android (C01)

Open `android-app/` in Android Studio, let Gradle sync, select a device and run the `app` configuration. The skeleton starts without a backend or test credentials.

On Windows, from `android-app/`:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

The second command requires a running emulator or connected device. Local SDK paths belong in `android-app/local.properties`, which is ignored by Git. See [Android setup](android-app/README.md) and [C01 validation evidence](docs/evidencias/C01/README.md).

## Configuration

## Usage

## Test users

## Project structure

## Authors
