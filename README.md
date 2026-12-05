# iOS Volume Bar Universal — 0.1.0 alpha

Rootless experimental port of [iOSVolume](https://github.com/muneebranjha10/iOSVolume) by s23_hype. Android 13+ initially because the original rendering code uses RuntimeShader. No LSPosed, network permission, screen capture or accessibility content retrieval.

## Setup
Download the debug APK from a successful Actions run, install, open the app, read the disclosure, enable custom volume controls and enable the service in Android Accessibility settings. Disable the switch or service to restore stock controls. If the overlay cannot attach, native volume events pass through.

## Scope
Original capsule, spring animation and edge rail source retained. Volume buttons adjust local media or call volume via AudioManager. The alpha intentionally uses classic material, does not replace the lock-screen panel and does not implement per-app volume, expanded mixer or live optical capture. OEM compatibility, Bluetooth routing, repeated keys, accessibility-service conflicts and calls require testing. The initial release is not a verified production APK.

Original GPLv3 license and third-party attribution retained. See LICENSE and app/src/main/assets/licenses.
