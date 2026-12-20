Unofficial **AI-assisted adaptation of selected Lurk patch behavior for Rumble
Android TV 2.12.1 (build 10202)**. Prepared with OpenAI Codex; credit to
[Jordan Woodson and Lurk contributors](https://github.com/jordanwoodson/lurk-morphe-patches).
Independently maintained and experimental; not an official Lurk release.

This release packages the same ten TV patches tested in dev.2. Changes in dev.3
are publishing metadata, a generated TV catalog and release/build tooling.
It does not add new playback behavior.

Includes video-ad blocking, selected analytics suppression, default quality,
remembered speed, local resume, autoplay off by default, configurable remote
seeking, local search-history suppression, and boosted-video/section Home filters.

**TV 2.12.1 only.** Other app versions and mobile Rumble are not supported.
Patch options are configured when patching; this is a subset of upstream features.
See the [TV README](https://github.com/thyaguster/rumble-tv-patches/tree/dev/rumble-tv)
for defaults, known limits, attribution and build instructions.

Import the `.mpp` as a local source, or add `thyaguster/rumble-tv-patches` as a
GitHub source in Morphe. If this release is not listed, enable prerelease versions
for the source. Patch the complete original TV APKM. No APK or signing key is
distributed with this release.

Build, Android API checks, generated catalog validation and patch application
with fingerprint validation passed. Runtime checks for the unchanged patch
behavior were performed in an Android 16 emulator with ARM64 translation.
The baseline is under user testing on a Shield; broader TV compatibility remains
unverified. `SHA256SUMS.txt` identifies the distributed bundle.
