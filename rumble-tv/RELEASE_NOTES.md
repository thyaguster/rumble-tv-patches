Unofficial **AI-assisted adaptation of selected Lurk patch behavior for Rumble
Android TV 2.12.1 (build 10202)**. Prepared with OpenAI Codex; credit to
[Jordan Woodson and Lurk contributors](https://github.com/jordanwoodson/lurk-morphe-patches).
Independently maintained and experimental; not an official Lurk release.

This update adds **Hide boosted videos in other feeds**, an optional patch for
paged search, channel, category, subscription, live and library video lists,
plus related-video lists. It removes entries carrying the app's boosted-video
metadata while preserving ordinary video, channel and playlist entries.
Other promotion formats are not covered. The existing Home filter remains separate.

Filtering happens after the app calculates paging keys from the original response.
An all-promoted page can become empty while retaining its next-page key. Native
placeholder counts and video tracking indices remain unchanged; input lists are
not mutated. The option is selected when patching, with no runtime settings toggle.

The bundle now offers **14 patches**. The original **10 selected by default** are
unchanged. Explicitly enable **Hide boosted videos in other feeds** in Morphe to
try it. Existing optional Fill screen, related-row hiding and TV settings remain
available. Earlier releases and locally tested APKs are preserved.

Validation: Gradle build, Android API check and all four existing host suites
passed. Fingerprint validation passed for the default ten, defaults plus the new
filter, all fourteen patches, and the new filter selected alone. An Android 16
ART probe passed 29 assertions against actual patched DEX in all three selections
that include the filter: mixed/null/unknown entries, DTO/domain/search-wrapper
boost metadata, both Page constructors, all-promoted pages retaining next keys,
placeholder counts, native count validation and related getters. Emulator smoke
checks covered online search, video playback and scrolling Live results.

The promoted cases use deterministic fixtures. Real signed-in subscription/library
feeds, every category/channel combination, physical Shield behavior and older
Android versions still need user testing. This is not a claim that every ad format
is blocked. Existing settings/playback behavior was covered in the earlier release;
this change does not add new player-control hooks.

[TV integration notes](https://github.com/thyaguster/rumble-tv-patches/blob/dev/rumble-tv/PORTING.md)
and the [status table](https://github.com/thyaguster/rumble-tv-patches#tv-port-status)
describe coverage and test limits. Source retains GPL-3.0 and upstream notices.

Refresh the GitHub source `thyaguster/rumble-tv-patches` in Morphe, enabling prereleases
if needed, or import the `.mpp` manually. Use the complete original TV APKM. This
release distributes no APKs or signing keys. `SHA256SUMS.txt` identifies the bundle.
