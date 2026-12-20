Unofficial **AI-assisted adaptation of selected Lurk patch behavior for Rumble
Android TV 2.12.1 (build 10202)**. Prepared with OpenAI Codex; credit to
[Jordan Woodson and Lurk contributors](https://github.com/jordanwoodson/lurk-morphe-patches).
Independently maintained and experimental; not an official Lurk release.

This update adds **TV patch settings**, an optional remote-friendly screen at
**Rumble Settings → TV patch settings**, at the top of the Settings sidebar.
It can change starting quality, remote skip interval, Fill screen and related-row
hiding on the device. Only controls for patches included in the build appear.
Include Fill screen and Hide related-video row too if you want to toggle them here.

The original ten-patch default selection is unchanged. All three optional patches
are unselected by default. Explicitly included Fill screen/related-row patches
start On, matching their previous behavior, and can then be turned Off in TV settings.
Other Home/privacy/search choices remain patch-time options for now. This is the
settings foundation; a sleep timer is not included in this release.

Saved choices persist across restarts and same-key updates. Reopen playback after
changes; quality is chosen when the next video starts. Restore patch defaults
clears only this screen's overrides, preserving native settings, saved speed and
resume data. Omitting the TV settings patch uses patch-time defaults and ignores
previous runtime overrides.

Validation: build and Android API check passed; all four host suites passed.
Fingerprint validation covered the default ten, all thirteen, settings plus the
ten defaults, and settings/quality/skip selected independently. The new Activity
is non-exported and absent from the default build's manifest.

In an Android 16 emulator with ARM64 translation, D-pad entry/choice dialogs worked,
values survived an update and force-stop, the native player selected 720p, and one
forward press moved 0:29 → 0:39 with the saved 10-second step. Turning Fill screen
and row hiding Off restored FIT playback and thumbnails. Reset restored patch
defaults. A selective build showed only quality/skip controls. Back returned to
Rumble, and reinstalling dev.5 restored the old Settings page without uninstalling.
The final entry uses the owning Fragment Activity and handles modern/legacy Back;
physical Shield and older Android runtime checks remain needed.

[TV integration notes](https://github.com/thyaguster/rumble-tv-patches/blob/dev/rumble-tv/PORTING.md)
and the [status/roadmap](https://github.com/thyaguster/rumble-tv-patches#tv-port-status)
are updated. Source retains GPL-3.0 and upstream notices.

Refresh the GitHub source `thyaguster/rumble-tv-patches` in Morphe, enabling prereleases
if needed, or import the `.mpp` manually. Use the complete original TV APKM. This
release distributes no APKs or signing keys. Previous releases remain available.
See the [TV README](https://github.com/thyaguster/rumble-tv-patches/tree/dev/rumble-tv)
for instructions and limits. `SHA256SUMS.txt` identifies the bundle.