# AIO Kiosk Demo

Sales demo app for the AIO Kiosk 22 (22" portrait, 1080x1920). Package `aio.kiosk.demo`.

It shows what the kiosk can do outside restaurants. The first mode is **retail**, built around a
sample store called Kestrel. Airline and healthcare modes come next and will share the same shell.

Everything is sample data. No stock system, loyalty system or payment provider is connected, and
no money moves.

## What it shows

Idle loop, home, browse, product page with stock by size (in this store, a nearby store, online),
aisle map, price check, offers, member sign-in by phone, bag, collect or deliver, receipt number,
tap to pay, order ticket. Also: call staff, reach mode for seated use, and a privacy timeout that
clears the session after 75 seconds without a touch.

## NFC

On the pay screen, any contactless card, phone or watch held to the reader completes the payment
step. The app only detects that something was presented. It reads nothing from the card and
charges nothing.

While the app is in front it holds the reader, so Android does not open another app or play its
own sound on a tap. A tap on any other screen shows a short hint.

The pay target is drawn where the reader sits behind the glass (x 415-670, y 1300-1490 on the
1080x1920 panel, see `TapZone` in `App.kt`). If NFC is off or missing the target works by touch.

## Presenter panel

Long-press the Kestrel logo on any screen. From there: jump to a screen, switch member prices or
reach mode, simulate a card tap, show the idle prompt, restart. It also says whether the NFC
reader is on.

## Build

Needs JDK 17 and the Android SDK (platform 35). Put the SDK path in `local.properties`
(`sdk.dir=...`).

    ./gradlew assembleRelease
    # app/build/outputs/apk/release/app-release.apk

Builds are signed with `demo.keystore` in the repo root (alias `demo`). It is not in git. Every
release must use the same keystore or the APK will not install over the previous one. To use a
different file or password set `KEYSTORE` and `KEYSTORE_PASS`.

Install: `adb install -r app-release.apk`

## Layout

- `app/src/main/java/aio/kiosk/demo/`
  - `MainActivity.kt`: full-screen activity, NFC reader mode, scaling to the 576x1024 dp design
  - `Model.kt`: products, bag, session state
  - `Ui.kt`: colours, type, icons, shared components
  - `App.kt`: shell and the shopping screens
  - `Checkout.kt`: price check, offers, member, bag and checkout screens
- `app/src/main/res/drawable-nodpi/`: photos
- `prototype/`: the earlier browser version of the same design, kept for quick sharing

Kotlin and Jetpack Compose, one activity, no network access.
