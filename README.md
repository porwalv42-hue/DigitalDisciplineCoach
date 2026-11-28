# Digital Discipline Coach

An Android app that helps users build healthier digital habits through local content detection, configurable protection, and progress tracking.

## Features

- Detects supported browsers using Android Accessibility and analyzes observed URLs on-device.
- Matches domains and URL keywords against a bundled blacklist.
- Provides intervention screens and tracks streaks locally.
- Avoids requesting internet access; app data backup is disabled.

## Build

Requires Android Studio, Android SDK 36, and JDK 17. Open the project in Android Studio, sync Gradle, then run the `app` configuration.

From the project root, run unit tests with:

```shell
./gradlew :app:testDebugUnitTest
```

The application ID is `com.digitaldiscipline.coach` (`com.digitaldiscipline.coach.debug` for debug builds). Minimum supported Android version is API 31.
