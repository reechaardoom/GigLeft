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
  - **With a ROM folder chosen**, the tall sizes show your ROM folders:
    - **3×3**: internal and SD side by side, below them the largest system folders with pixel-art console icons
    - **2×3**: the same in a narrower layout
    - **1×3**: percentages on top, below them icons and sizes
    - as many folders as fit into the widget's height (up to 10)
- **Optional ROM folder breakdown:** pick your ROM folder in the app; the app lists every system folder with its icon and size, and the tall widget sizes show which systems take up the most space (e.g. PS2 84 GB, Switch 61 GB …). Folders are recognised by name (`ps2`, `PS2`, `playstation2`, …); unknown folders get a neutral controller icon
- **Tap to refresh**; also refreshes automatically every 30 minutes
- **App view** with animated rings, black background, landscape layout for the Thor's top screen
- Shows "not inserted" when no SD card is present
- **English and German**, follows the system language
- Sizes match Android's settings (1 GB = 1000³ bytes)

## Privacy

GigLeft requests **no permissions**: no internet, no general file access, no analytics. It only reads used and total storage size from the system.

The ROM folder feature is optional. If you use it, you pick one folder in Android's own folder picker, and GigLeft gets read access to **that folder only**. It reads folder names and file sizes, never file contents. You can remove the folder in the app at any time, which also gives the access back.

## Install

1. Download `GigLeft-x.y.apk` from [Releases](../../releases).
2. Open it on your device and allow installing from unknown sources if asked.
3. Long-press the home screen → **Widgets** → **GigLeft**.

## Build from source

Open the project folder in **Android Studio** and press **Run**.
If Android Studio asks for a Gradle JVM, pick **JDK 17 or 21**.

- minSdk 30 (Android 11), targetSdk 34
- Kotlin, no external libraries

## Pixel art

The console icons are original pixel art drawn for GigLeft. They are simplified drawings, not official artwork. Game Boy, Nintendo DS, PlayStation and all other console names are trademarks of their respective owners; GigLeft is not affiliated with them.

## License

[MIT](LICENSE)
