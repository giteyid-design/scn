# List Check — Android APK project

Android 7.0 or later. Optimized for an Android D-pad phone and a small screen. The interface and 4,118-entry fallback list are bundled into the APK; barcode scanning uses a native camera activity, without a browser scanner download or Google Play Services.

The list updates from `https://list.embeddtk.com/chasdei-slotfina.json`. Native HTTPS fetching means this APK does not need browser CORS settings. Updating that R2 file updates the list without rebuilding the APK. Cached/bundled list dates remain visible.

## Build in Android Studio

1. Install/open Android Studio and open this extracted project folder.
2. Select JDK 17 and let Gradle synchronize. Install Android SDK Platform 35 if prompted.
3. Choose Build → Build APK(s), or use the Terminal to run `gradlew.bat :app:assembleDebug` on Windows (`./gradlew :app:assembleDebug` on macOS/Linux).
4. Install `app/build/outputs/apk/debug/app-debug.apk` on the phone.

## Build using GitHub Actions

Upload this project into the root of a repository, including its `.github/workflows` folder and Gradle wrapper JAR. In GitHub, select Actions → Build Android APK → Run workflow. After success, download the List-Check-APK artifact, extract it and install `app-debug.apk`.

This produces a signed debug APK for testing. Before distributing app updates, configure a persistent release signing key that you control; retain that key for future releases. No signing key or credential is included in this project.

## D-pad controls

Up/down moves focus, OK/Enter selects, and number keys start manual barcode entry. Back returns to the previous screen. In the native camera scanner, Left/Right adjusts supported digital zoom in roughly 0.25x steps up to 3x, OK toggles the light when available, and Back cancels. Unsupported zoom or flash is reported on screen. No sound is played. The app requests camera permission only when opening the scanner.

The embedded web interface uses the same tested lookup engine as the web version. Its JavaScript bridge only exposes native scanning and a fixed list-download URL. Navigation and web resource loading are restricted to the app's bundled HTTPS assets. The scanner accepts UPC-A, EAN-13 and EAN-8. Compressed UPC-E expansion is not included.

## Scanning improvements in 1.1

The scanner requests the largest supported preview up to 1280 pixels per side and about 1.2 megapixels; a camera with only lower resolutions uses its best available preview. The preview fits inside the display without cropping, and the scanning window covers 95% of the screen width. Continuous focus and centered metering are enabled where supported; the camera library falls back when hardware capabilities are missing. ZXing TRY_HARDER scans more rows, while restricting detection to UPC-A, EAN-13 and EAN-8.

Software zoom helps framing but cannot recover missing image detail. For blurry barcodes, move slightly farther away; for shiny packaging, change the angle to reduce glare.

## Contrast scanning in 1.2

Up/Down cycles Normal, Auto contrast and B/W contrast. The selected mode is remembered. Auto contrast is the default: it first runs the original grayscale decoder, then stretches each image row's useful grayscale range and periodically tries local black/white thresholding. B/W contrast always tries the local threshold after an unsuccessful original read. Enhanced reads need two matching results within two seconds, with the existing barcode format and checksum checks.

B/W mode also requests a monochrome preview when the camera advertises that effect. On cameras without that effect the preview can remain in color; the decoding pipeline still processes grayscale and black/white pixels. No images are uploaded. Contrast enhancement can help faint bars or uneven lighting; it cannot recover detail lost to blur or inadequate camera resolution.

## Installation

Download the APK from the repository Releases page. Uninstall the previous test app before installing 1.2: the earlier signing-key cache did not persist. Version 1.2 explicitly uses a test keystore under .debug-signing/list-check.jks, cached by the build workflow. Product data remains available from the bundled list and online update URL. The CI workflow caches the explicit test signing key; cache loss can require another reinstall. Production releases should use a persistent owner-controlled signing key.

## Status

Version 1.2 passed compilation, 11 unit tests including low-contrast and uneven-lighting fixtures, all 4,118 barcode lookup checks, Android lint, signature verification, and a 240x320 Android 11 emulator reinstall/camera-controls smoke test. Download https://github.com/giteyid-design/scn/releases/download/v1.2-test/List-Check-1.2.apk. Physical barcode-reading performance still needs testing on the XP3900.

The native scanner uses ZXing Android Embedded (Apache 2.0): https://github.com/journeyapps/zxing-android-embedded
The Gradle 8.9 wrapper files were obtained from the official gradle/gradle repository, tag v8.9.0 (Apache 2.0).
