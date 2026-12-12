# GigLeft

A small, resizable Android home screen widget that shows how much storage is used on the **internal storage** and the **SD card**.

Made for the **AYN Thor** with the **Cocoon** frontend, but it works on any Android 11+ device and launcher.

<!-- Screenshots: put images in a /screenshots folder and uncomment
<p>
  <img src="screenshots/widget-1x1.jpg" width="160">
  <img src="screenshots/widget-2x1.jpg" width="320">
  <img src="screenshots/widget-3x3.jpg" width="320">
</p>
-->

## Features

- **One widget, resizes itself:** the layout adapts automatically
  - **1×1**: internal and SD percentage, stacked
  - **2×1**: side by side
  - **2×2**: big percentages plus used / total GB
  - **3×3**: "GigLeft" header, used, total and free space for both
- **Tap to refresh**; also refreshes automatically every 30 minutes
- **App view** with animated rings, black background, landscape layout for the Thor's top screen
- Shows "not inserted" when no SD card is present
- **English and German**, follows the system language
- Sizes match Android's settings (1 GB = 1000³ bytes)

## Privacy

GigLeft requests **no permissions**: no internet, no file access, no analytics. It only reads used and total storage size from the system.

## Install

1. Download `GigLeft-x.y.apk` from [Releases](../../releases).
2. Open it on your device and allow installing from unknown sources if asked.
3. Long-press the home screen → **Widgets** → **GigLeft**.

## Build from source

Open the project folder in **Android Studio** and press **Run**.
If Android Studio asks for a Gradle JVM, pick **JDK 17 or 21**.

- minSdk 30 (Android 11), targetSdk 34
- Kotlin, no external libraries

## License

[MIT](LICENSE)
