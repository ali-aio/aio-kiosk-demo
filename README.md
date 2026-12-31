# AIO Kiosk demo (`aio.kiosk.demo`)

Sales demo for the AIO Kiosk 22: a sample retail self-service flow
(browse, sizes and stock, bag, collect or deliver, tap to pay, receipt).
Everything is mocked; no backend, no network.

- `www/` the demo itself, one HTML page with local images and fonts.
  Open `www/index.html` in a browser for the presenter view, or add `?kiosk=1`
  for the full-screen kiosk view.
- `src/` a full-screen WebView shell that serves `www/` from the APK.
- `build.sh` builds the APK with the Android SDK command-line tools (no Gradle).

## Build

    ./build.sh 1.0.0 1        # versionName versionCode

Needs `ANDROID_HOME` (build-tools 35.0.0, platform android-35) and JDK 17.
The APK lands in `build/`. A signing key `demo.keystore` is created on the
first build and is not committed: keep using the same file, or updates will
not install over an older build.

## Install

    adb install -r build/aio-kiosk-demo-1.0.0.apk

Designed for 1080x1920 portrait; other screens are scaled to fit.

## Notes

- Sample brand "Kestrel", sample products and prices.
- Product photos: Pexels and Shopify Burst free licences. Some sneakers are
  recognisable brands; swap them before showing a retailer that does not stock them.
- The tap target on the pay screen sits where the NFC reader is behind the glass
  on the Kiosk 22.
