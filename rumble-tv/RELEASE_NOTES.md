Unofficial **AI-assisted adaptation of selected Lurk patch behavior for Rumble
Android TV 2.12.1 (build 10202)**. Prepared with OpenAI Codex; credit to
[Jordan Woodson and Lurk contributors](https://github.com/jordanwoodson/lurk-morphe-patches).
Independently maintained and experimental; not an official Lurk release.

This update adds two optional TV patches:

- **Sleep timer**: start, inspect or cancel an elapsed-time timer in TV patch
  settings. Choices are 1, 5, 10, 15, 30, 45, 60, 90 or 120 minutes. Expiry pauses
  the native TV player through its normal controls path. Time continues during
  manual pauses and video changes; the timer is Off after process restart/update.
  It does not resume playback, power off the TV or control a cast receiver.
- **Hide streams**: exact channel/category names and literal title/tag keywords,
  ignoring case. Rules are comma/newline separated, start empty and persist locally.
  Applies to Home, related and paged video lists, including channel/library pages.
  Non-video cards pass through. All-hidden pages retain their server next keys.
  Cached cards require a list reload or app restart before changes appear.

Both automatically include **TV patch settings**. The bundle offers **16 patches**;
its original **10 selected by default** remain unchanged. Restore patch defaults
now also clears stream rules and cancels the timer, preserving native settings,
saved speed and resume data. Previous releases remain available.

Reviewed upstream Lurk 1.31.1's newer Rumble ad-filtering changes. The newer mobile
HomeSectionDto.items field is absent from TV 2.12.1; this port already filters its
initial video list and deferred Home video list. Added an Android Home regression
check. This does not claim coverage of every advertising format. The upstream
casting sleep-timer fix is for playback cast from mobile, not this native TV app.
The comparison table now covers upstream's 51 Rumble patches; inherited mobile
source is not merged or published as a new mobile build.

Build, Android API checks, host tests, fingerprint checks and runtime validation
are recorded in the TV README. All sixteen, defaults-only and each new patch
selected alone passed fingerprint checks. Android DEX probes passed 33 boosted
filter assertions and 19 stream-rule assertions (also on filters-only). The
five host suites passed. In an Android 16 emulator, a one-minute timer paused
actual playback at 0:19 and it stayed paused; manual Play resumed it. D-pad
timer start and reset worked. A saved channel rule survived restart and removed
that channel's Home card while other channels remained; Clear/reset worked.
A timer-only build showed only its controls. Same-key rollback to dev.7 succeeded
without uninstalling and restored its earlier settings page.
Physical Shield, older Android versions and real
signed-in feeds still need user testing. These are experimental fixed-version
adaptations with different settings, timer semantics and filtering scope.

[TV integration notes](https://github.com/thyaguster/rumble-tv-patches/blob/dev/rumble-tv/PORTING.md)
and the [status table](https://github.com/thyaguster/rumble-tv-patches#tv-port-status)
provide details. Source retains GPL-3.0 and upstream notices.

Refresh the GitHub source `thyaguster/rumble-tv-patches` in Morphe, enabling prereleases
if needed, or import the `.mpp` manually. Use the complete original TV APKM. This
release distributes no APKs or signing keys. `SHA256SUMS.txt` identifies the bundle.
