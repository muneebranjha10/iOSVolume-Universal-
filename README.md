# iOS Volume Bar Universal

Independent rootless port of [iOSVolume](https://github.com/muneebranjha10/iOSVolume), by s23_hype. Development preview; device compatibility and builds are not yet verified.

The intended backend uses an opt-in AccessibilityService for volume buttons and AudioManager for local volume. The app does not read accessibility window content, collect text, capture screens or use the network. Native volume controls remain the fallback when the service is disabled or cannot handle a key. No root or LSPosed needed.

Original renderer and third-party license notices will be preserved in the port. Live optical backdrop sampling is not part of the first milestone.
