# iOS Volume Bar Universal — 0.4.0 alpha

Rootless experimental port by s23_hype, Android 13+. No root, LSPosed, network permission, screenshot access or accessibility content retrieval.

## Compatibility-first
The default mode observes changes to local audio streams using public AudioManager APIs and displays an independent Canvas capsule using an accessibility overlay. The native volume panel may also appear. Optional hardware key replacement is off by default and requires a successfully drawn overlay before swallowing keys. Hardware key filtering may not be delivered on some devices. Lock screen and fixed-volume devices retain native behavior. Original optical sources and notices remain in the repository, but live optical refraction and the expanded mixer are not enabled.

## Test independently
Install a successful Actions artifact, open Setup, use the in-app media slider to verify audio without any accessibility permission. Enable custom controls and the accessibility service, return to Setup and press Test overlay. The diagnostics show connected state, actual overlay draw count, observed volume changes and key events. Press hardware keys at a non-limit volume. In Help, copy the report if anything fails. Optional replacement is experimental; only use after passive mode works. Disable the service to restore stock behavior.

Device testing is required; a successful APK build does not demonstrate on-device compatibility. Original GPLv3 license and upstream credits retained.
