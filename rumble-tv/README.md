# Rumble TV patches

Unofficial **AI-assisted adaptation of selected Lurk patch behavior for Rumble
Android TV 2.12.1 (build 10202)**, package `com.rumble.battles`.
Compatible with Morphe. Current TV bundle: **1.1.0-dev.8**, experimental.

For upstream maintainers: [TV targets and integration notes](PORTING.md).
For users and contributors: [port coverage and priorities](ROADMAP.md).

Prepared with OpenAI Codex using TV-specific bytecode targets and a small Java
extension. Credit to [Jordan Woodson and Lurk contributors](https://github.com/jordanwoodson/lurk-morphe-patches)
for the upstream project and behavior used as reference. This is independently
maintained, not an official Lurk release or endorsed by its author, Rumble or
the Morphe project. It is not a complete port of Lurk's mobile patches.

## Supported app

Only **Rumble Android TV 2.12.1 / 10202** was tested. The mobile app uses the same
package name, so verify the TV version. Use the complete APKMirror APKM with its
split resources and native libraries. No APKs, signing keys or decompiled app
code are distributed here.

## Included patches

| Patch | Behavior and limits |
| --- | --- |
| Block video ads | Uses the app's empty video-ad result and suppresses video-ad reports. Embedded sponsorships remain. |
| Disable analytics and tracking | Disables selected Rumble, Firebase and AppsFlyer collection paths and advertising permissions. Also stops server watch-history updates; this is not a blanket network filter. |
| Default video quality | Chooses the nearest available quality to the configured height. Default 1080p; manual selection still works. |
| Remember playback speed | Persists speed selected in the native TV menu. Live streams without rewind retain the original normal-speed rule. |
| Prefer local resume position | Uses device-local progress, including while signed out. Preserves explicit restart and near-end handling. |
| Disable autoplay by default | Defaults next-video autoplay to off. Saved choices and the native player setting still take precedence. |
| Remote skip interval | Configurable seek step: 5, 10, 15, 30 or 60 seconds. Default 30 seconds; original seek restrictions apply. |
| Don't save search history | Stops saving local queries and hides earlier queries without deleting them. Online search and server suggestions still work. |
| Hide boosted Home videos | Filters promoted cards from initial and deferred Home video lists. Other feeds are unaffected. An all-promoted row can become empty. |
| Hide boosted videos in other feeds | Optional, unselected by default. Filters boosted video entries from paged search/channel/category/subscription/live/library lists and related lists. Preserves server paging keys even for all-promoted pages. Keeps ordinary video/channel/playlist entries. Other promotion formats are not covered. |
| Hide Home sections | Hides rows by kind or exact title, ignoring case. Defaults to Shorts. Options accept comma-separated kinds/titles; empty options keep all rows. |
| Fill screen | Optional, unselected by default. Uses the TV surface's existing zoom mode in landscape, cropping the edges. Preserves portrait layouts, PiP and existing non-Fit modes. |
| Hide related-video row | Optional, unselected by default. Hides the player's Up Next thumbnail row and skips its remote focus target. Keeps named playlists, search and the underlying autoplay queue; the next-video countdown overlay remains. |
| TV patch settings | Optional, unselected by default. Adds a remote-friendly settings screen at the top of the native Settings sidebar. Configures installed playback options, sleep timer and stream rules on this device. |
| Sleep timer | Optional. Automatically includes TV patch settings. Start/cancel a 1–120 minute elapsed-time timer that pauses native playback. Counts across pauses and video changes; Off initially and after process restart. |
| Hide streams | Optional. Automatically includes TV patch settings. Channel/category names match exactly; title/tag keywords match literal substrings. Comma/newline-separated rules ignore case and start empty. Applies to Home/related/paged video lists, including channel/library pages; non-video cards pass through. |

Each public patch can be selected independently. Patch-time options remain the
defaults; TV settings can override four playback options and configure the two new features.
This adaptation does not include Lurk's mobile settings screen. Its defaults and
supported features differ from upstream.

The default selection remains the earlier ten patches. Enable **Fill screen**
or **Hide related-video row** explicitly when patching. **TV patch settings** is
also opt-in, as is **Hide boosted videos in other feeds**. The latter is a
patch-time filter and does not add a TV settings control. Compatibility requires version
2.12.1 **and build 10202**, since the mobile app shares the package name.

## Change playback options on your TV

Include **TV patch settings** when patching, then open **Settings → TV patch
settings** in Rumble. The entry is at the top of the Settings sidebar. Use the
remote's D-pad and OK to change starting quality, skip interval, Fill screen or
the related-video row. Back returns to Rumble. Choice dialogs focus the saved value.

Only controls whose patches are included appear. Include **Fill screen** and
**Hide related-video row** too if you want to toggle them on the TV. Explicitly
including either patch starts it On, preserving its previous behavior; turn it
Off in TV settings if desired. The normal ten-patch default selection is unchanged.

Choices persist locally across restarts and same-key updates. Reopen playback
after changing options; starting quality is applied when the next video starts.
**Restore patch defaults** clears playback overrides and stream rules, and cancels the timer. It preserves
the separately saved playback speed, native app settings and local resume data.
If the TV settings patch is omitted, patch-time defaults apply and saved runtime
overrides are ignored. Home filters, privacy choices and other options remain
patch-time settings for now.

## Sleep timer and video filtering

Select **Sleep timer** and/or **Hide streams** in Morphe. Their TV settings
dependency is included automatically; the original ten default patches are unchanged.
Open **Settings → TV patch settings** with the remote.

The sleep timer offers Off, 1, 5, 10, 15, 30, 45, 60, 90 and 120 minutes, with a
remaining-time display. It pauses the native TV player when elapsed time runs out.
Time keeps counting during manual pauses and across video changes. It never
starts/resumes playback, turns the TV off or controls a separate cast receiver.
The timer is not persisted: force-stop, process death, restart or an app update
cancels it. Replacing the timer starts a fresh duration. Back dismisses a choice
dialog without changing the existing timer; Off cancels it.

Filter rules start empty. Enter exact channel display names, exact category
names, and/or literal words/phrases in video titles or tags. Separate entries
with commas or new lines; matching ignores case and uses no regular expressions.
Rules persist locally across restarts and same-key updates. Clear a rule list to
disable that criterion. Filters apply when lists are loaded again: already cached
cards may remain until navigation reloads them or the app is restarted. Restarting
also cancels an active sleep timer. The TV port filters channel and library video
pages too, unlike upstream's exclusions; playlist/channel cards themselves remain.
Server next-page keys and counts are retained even for an all-hidden page.

## Upstream review, 2026-12-30

Reviewed Lurk 1.31.1's Rumble changes from December 22–23. The newer mobile
HomeSectionDto.items field is absent from TV 2.12.1. This port already filters
its initial videos getter and deferred claim video list; the review added an ART
Home regression check rather than a speculative new hook. This is a fixed-version
source review, not proof that every promotion format is covered. Mobile casting
sleep-timer fixes do not supply a native TV timer automatically. The new TV timer
and filters are independent implementations with the differences above. See
[the 51-patch comparison](ROADMAP.md#complete-upstream-comparison).

## Build and use

Build this directory as its own Gradle project, independently of the upstream
mobile build at the repository root. Requirements: JDK 21+, an Android SDK with
platform `android-36`, and access to the pinned Gradle dependencies. Set
`JAVA_HOME` and `ANDROID_HOME`. The Morphe Gradle plugin may require GitHub
Packages credentials as described in the upstream development guide.

From this directory:

```powershell
.\gradlew.bat buildAndroid --console=plain
```

On Linux/macOS, use `bash ./gradlew buildAndroid --console=plain`.
The output is `patches/build/libs/patches-1.1.0-dev.8.mpp`.
Import it as a local source in Morphe, or add the GitHub source `thyaguster/rumble-tv-patches` (enable prereleases if needed), then select the original TV APKM.
Use this bundle on its own rather than combining it with mobile Rumble patches
or an earlier TV bundle.

Example with Morphe Desktop's CLI, substituting paths to your files:

```powershell
java -jar MORPHE_DESKTOP.jar patch ORIGINAL.apkm `
  -p patches/build/libs/patches-1.1.0-dev.8.mpp `
  -o RUMBLE_TV_PATCHED.apk --validate
```

Keep your own signing key for future updates. A locally signed APK generally
cannot update an officially signed app. Builds signed with the same local key
can replace earlier TV builds while retaining app data. Keep a previous patched
APK to reinstall if you need to roll back.

## Validation and status

Experimental; the TV baseline is under user testing on a Shield. Runtime checks
used an isolated Android 16 emulator with ARM64 translation. They do not establish
that every feature works on every TV.

- Gradle build and Android API check passed. Current fingerprint validation covers the default ten, all sixteen, Hide streams alone and Sleep timer alone (including their dependencies). Earlier settings/quality/skip and boosted-filter combinations also passed.
- APK signature/alignment verified locally; each new Home filter also applied independently.
- Verified Home loading, online search and video playback. Observed a real Boosted card disappear while adjacent ordinary videos remained.
- A sections-only build hiding `Editor Picks` opened on Sports instead.
- Verified update and rollback without uninstalling. Earlier rounds checked autoplay defaults, a 30-second seek step, speed persistence and local resume.
- Filter tests cover empty/null lists, immutable inputs, ordering, promoted videos, section kinds and exact case-insensitive title matching.
- Related-row emulator checks verified the same video before/after, repeated remote navigation, native Settings and autoplay advancing to another video at the end. Default-selection reinstall restored the row without clearing data.
- TV settings checks verified D-pad entry, saved-choice focus, force-stop/update persistence, reset, and Back returning to Rumble. A saved 720p preference appeared in the native quality menu; a saved 10-second step moved paused playback from 0:29 to 0:39. A selective build hid controls for absent patches, and reinstalling dev.5 restored its native Settings page.

- Boosted filtering passed 33 assertions on actual patched DEX in the all-sixteen build, including initial Home. Stream rules passed 19 assertions in all-sixteen and filters-only builds: typed channel/category/title/tag matching, case, literal rules, mixed/null/unknown entries, Home/related lists, clearing rules and next keys for all-hidden pages. These are deterministic fixture checks; real signed-in feeds and physical TV behavior still need testing.
- In Android 16, a one-minute timer paused real playback at 0:19; the position stayed fixed across repeated later checks, and manual Play resumed it. D-pad navigation selected/started a five-minute timer; restoring defaults canceled it. A channel rule entered through the dialog survived force-stop and removed that channel's initial Home card while other channels remained. Clear removed the rule, and reset showed all rule lists empty. Physical Shield keyboard behavior, signed-in lists and older Android remain unverified.
- A timer-only build showed just the timer controls. Reinstalling the previous dev.7 APK with `install -r` succeeded and restored its four-control settings page without uninstalling. Old APKs/bundles remain archived; no physical device was changed.

Run the host checks with PowerShell and JDK 21+: `./test-home-filters.ps1` and
`./test-video-scaling.ps1`.
Run `./test-player-ui.ps1` for the related-row policy and queue-preservation checks.
Run `./test-runtime-settings.ps1` for preference defaults, opt-in isolation,
stored/invalid values, Auto passthrough and reset behavior.
Run `./test-sleep-timer.ps1` for elapsed deadlines, cancellation, timer replacement,
player replacement/reset, expiry once, missing players and invalid input.
Run `./test-feed-filters-art.ps1 -Apk PATH_TO_PATCHED_APK -Serial emulator-5580`
for the optional other-feed patch's actual DEX checks (set `JAVA_HOME` and
`ANDROID_HOME`; start a development emulator first). The probe does not install
the app or access account data.
Add `-Probe FilterRulesProbe` to check the Hide streams bridges and policies on
an APK including that patch. Host scheduling/DTO fixtures do not verify native
pause behavior; keep the Android playback checks when changing timer hooks.
They run the production filtering loops with fixture implementations of the
DTO/configuration bridges; they do not verify Android bytecode injection.
The scaling tests supply minimal Android context fixtures and a fixture ZOOM
enum bridge. Emulator comparison showed the same portrait-format video change
from a visible 404×720 FIT surface to a cropped 1280×720 surface in landscape.
Real TV picture-in-picture has not been exercised; its guard has host coverage.
Named-playlist preservation has host coverage and unchanged underlying player
code; a real named playlist on a signed-in TV/account has not been exercised.
Targets include obfuscated names and require inspection/testing before supporting
another release. Report TV issues to this fork rather than upstream Lurk.

## License and attribution

[GPL-3.0](LICENSE). See [NOTICE](NOTICE) for preserved upstream attribution and
naming terms. The TV build also uses the
[Morphe patches template](https://github.com/MorpheApp/morphe-patches-template).
AI assistance does not imply review or endorsement by upstream maintainers.

## Publishing TV updates

Keep the tested APK and its signing key outside Git. Bump this subproject's
version, update `RELEASE_NOTES.md`, and run `buildAndroid generatePatchesList`
followed by all four host test scripts. Run `prepare-release.ps1 -OutputDirectory
ABSOLUTE_OUTPUT_PATH` to validate the catalog and generate the root source
metadata plus release assets. Do not edit the generated catalogs by hand.

Commit the TV changes and generated metadata. Keep `main` and `dev` on the same
TV release commit while this experimental fork has a single release channel:
clients can read either branch's `patches-bundle.json`. Publish a GitHub prerelease
tag matching `vVERSION`, attaching only `patches-VERSION.mpp` and
`SHA256SUMS.txt`; use `RELEASE_NOTES.md` for its description. Check the published
download against the local checksum. The inherited mobile release jobs are
gated to upstream and do not implement this process.
