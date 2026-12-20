Unofficial **AI-assisted adaptation of selected Lurk patch behavior for Rumble
Android TV 2.12.1 (build 10202)**. Prepared with OpenAI Codex; credit to
[Jordan Woodson and Lurk contributors](https://github.com/jordanwoodson/lurk-morphe-patches).
Independently maintained and experimental; not an official Lurk release.

This update adds **Fill screen**, an optional patch that uses the TV player's
existing zoom mode for landscape playback, cropping the edges. It is **unselected
by default**. The earlier ten patches retain their default selection. Enable Fill
screen explicitly when patching if you want cropping.

The TV player uses a custom SurfaceView, unlike the mobile app's Media3 layout.
The patch preserves portrait layouts, an existing non-Fit mode and picture-in-picture.
PiP Activity detection is guarded for Android API 26+ and unwraps Activity contexts.
Compatibility now requires both version 2.12.1 and **build 10202**.

For upstream maintainers, [TV integration notes](https://github.com/thyaguster/rumble-tv-patches/blob/dev/rumble-tv/PORTING.md)
document each target, extension bridge, default difference and validation step.
The implementation can remain a standalone TV bundle or supply TV-specific targets
for integration into a combined bundle. Source retains GPL-3.0 and upstream notices.

Validation: build and Android API check passed; default (ten patches), Fill screen
enabled (eleven) and Fill screen alone selections applied with fingerprint validation.
Host tests cover orientation, dimensions, existing modes, wrapped contexts, PiP and
older-SDK guards. On an Android 16 emulator with ARM64 translation, the same video's
visible surface changed from 404×720 FIT to cropped 1280×720 playback in landscape.
Default-selection playback restored FIT without uninstalling. PiP on a real TV is
not yet tested; the baseline is under user testing on a Shield.

Import the `.mpp` as a local source, or add `thyaguster/rumble-tv-patches` as a GitHub
source in Morphe. Enable prerelease versions if needed. Use the complete original
TV APKM. This release distributes no APKs or signing keys. Previous releases remain
available for rollback. See the [TV README](https://github.com/thyaguster/rumble-tv-patches/tree/dev/rumble-tv)
for defaults, known limits and build instructions. `SHA256SUMS.txt` identifies the bundle.