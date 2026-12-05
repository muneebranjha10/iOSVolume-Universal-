# iOS Volume Bar Universal — 0.3.0 alpha

Rootless experimental port of [iOSVolume](https://github.com/muneebranjha10/iOSVolume) by s23_hype. Android 13+. No LSPosed, network permission, screen capture or accessibility content retrieval.

## First launch
Install the APK from a successful Actions run. Open the Setup tab, enable custom controls, open Accessibility settings and enable iOS Volume Bar Universal under Installed apps (or Downloaded apps). Return to Setup and confirm READY / CONNECTED. Tap Test overlay and look for the capsule; then press the hardware volume keys. The app displays a live event counter and service status. If Android restricts Accessibility for sideloaded apps, review App info only if you trust this APK; do not circumvent device or administrator restrictions.

The Style tab contains a local interactive renderer preview (no permission or real volume changes) and appearance controls. Help includes a diagnostic report, optional compatibility observer and instructions for restoring stock controls.

## Scope
Original capsule, spring animation, edge rail and edge lighting sources retained. Safe slider fallback if renderer fails. Volume buttons adjust local media or call volume via AudioManager where supported. Locked screens retain stock behavior. Compatibility observer may show alongside the native panel. No per-app volume, expanded mixer or live optical capture. No device compatibility guarantee.

Original GPLv3 license and third-party attribution retained. See LICENSE and app/src/main/assets/licenses.
