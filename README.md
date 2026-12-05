# iOS Volume Bar Universal — 0.2.0 alpha

Rootless experimental port of [iOSVolume](https://github.com/muneebranjha10/iOSVolume) by s23_hype. Android 13+. No LSPosed, network permission, screen capture or accessibility content retrieval.

## Testing
Install only an APK from a successful Actions run. Open the app, enable custom controls, then enable its accessibility service. Return to the app and check that the service is CONNECTED. Use Test overlay to verify rendering independently of key filtering. Press volume buttons and check the counter. If the counter stays at zero, try the opt-in compatibility observer; it shows a custom panel on observed volume changes but cannot hide the stock panel. Disable the service to restore native behavior.

## Scope
Original capsule, spring animation, edge rail and edge lighting sources retained. A safe slider fallback is available if the original renderer fails. Volume buttons adjust local media or call volume via AudioManager where supported. Locked screens retain stock behavior. No per-app volume, expanded mixer or live optical capture. No device compatibility guarantee. CI uses the original project's Android SDK setup and verifies the APK signature before publishing an artifact.

Original GPLv3 license and third-party attribution retained. See LICENSE and app/src/main/assets/licenses.
