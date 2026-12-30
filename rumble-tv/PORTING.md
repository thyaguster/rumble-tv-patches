# Reusing the TV implementation

This document describes the independently maintained, AI-assisted TV adaptation.
It is intended to help Lurk's maintainers reuse selected changes or integrate a
separate TV target. Credit and notices are in [README.md](README.md) and
[NOTICE](NOTICE); the source retains its [GPL-3.0 license](LICENSE).

## Identify the TV app before selecting targets

The tested input is **Rumble Android TV 2.12.1, version code 10202**, package
`com.rumble.battles`, supplied as an APKMirror APKM with ARM64/ARMv7 splits.
The package name alone does not distinguish it from mobile Rumble. The shared
TV compatibility declaration now requires both version name and version code.
These targets were inspected against that input; no other TV release is claimed.

Keep the mobile compatibility declaration separate. Adding 2.12.1 to a mobile
patch's version list does not supply the methods/layouts used by this TV app.
If integrating into one bundle, dispatch to TV-specific matchers and retain
single-match checks before changing code. Do not select the mobile and TV
implementation against the same APK just because their package names agree.

## TV targets and behavior

Descriptors below are exact targets for this build, not names expected to remain
stable across versions. The Kotlin sources contain the full parameter signatures
and instruction/reference checks.

| TV feature | Source | Main target or hook |
| --- | --- | --- |
| Video ads | `patches/Privacy.kt` | `com/rumble/domain/rumbleads/model/repository/a`: existing empty/success results for ad fetch/report methods. |
| Analytics/tracking | `patches/Privacy.kt` | `com/rumble/domain/events/model/repository/a`, `ta/a`, `ka/b`, and manifest collection/advertising settings. |
| Starting quality | `patches/Playback.kt` | `com/rumble/videoplayer/player/e.A(LHd/g;)V`, resolution/adaptive field reads `LHd/g;->X:I` and `j0:Z`. |
| Speed persistence | `patches/Playback.kt` | Application `onCreate`, `Jd/k.<clinit>`'s scope-to-speed map and `Pd/r.invoke`'s selected-speed `Map.put`. |
| Local resume | `patches/Playback.kt` | `com/rumble/domain/video/domain/usecases/f.b(VideoEntity,Z,ContinuationImpl)Object`, resume-source selection before the original duration/near-end checks. |
| Autoplay default | `patches/Extras.kt` | `sc/b.emit`'s missing-preference branch and `UserPreferenceManager$autoplayFlow$2.invokeSuspend`'s error fallback. |
| Remote seek step | `patches/Extras.kt` | `com/rumble/videoplayer/presentation/internal/controlViews/d.invoke`, shared 10000 ms literal used by allowed seek paths. |
| Local search history | `patches/Extras.kt` | `com/rumble/domain/search/model/repository/b` query writer and local all/filtered-query readers. Network search is separate. |
| Promoted Home cards | `patches/Home.kt` | Initial `HomeSectionDto.l()` and the video-only deserialized list in `HomeRepositoryImpl$claimHomeSection$2.invokeSuspend`. |
| Home sections | `patches/Home.kt` | `HomeLayoutData.a()` before UI/domain mapping; `HomeSectionDto.f()` kind and `k()` title. |
| Fill screen | `patches/Scaling.kt` | **`Od/x.onMeasure(II)V`**, a custom `SurfaceView`. Its `ResizeMode` field is `i`; enum fields `d`/`e` are FIT/ZOOM. Mobile's `AspectRatioFrameLayout` is not the TV rendering target. |
| Hide related-video row | `patches/PlayerUi.kt` | Row-only `player/e.Z1:LKd/a;` read in `TvControlsViewKt$TvControlsView$lambda$42$$inlined$ConstraintLayout$5.invoke`, plus two presence/focus reads in TV controls `d.invoke`. |
| TV patch settings | `patches/Settings.kt` | SettingsHeadersSupportFragmentV4 view creation/resume, the settings header key interceptor `C3/b.d(KeyEvent)Z`, and a private framework Activity declared only when selected. |

Source paths in the table are relative to
`patches/src/main/kotlin/local/rumbletv/`.

## Important implementation details

- The extension dependency in `patches/Shared.kt` embeds one compiled DEX even
  when several public patches need it. Selecting a feature independently must
  still load its extension and bridge hooks.
- The injected namespace is `local.rumbletv`, separate from upstream extensions.
  `PlaybackPreferences` stores enum names in `rumble_tv_patches/playback_speed`.
  If integrating with upstream settings, migrate these deliberately rather than
  silently breaking existing speed preferences.
- DTO bridges in `HomeFilters` and `VideoScaling` are filled at patch time. They
  use typed field/getter access; ordinary filter loops contain no reflection.
- Initial and deferred Home requests take different paths. Filter only the
  deferred **video** list; the adjacent category/creator/playlist lists contain
  different types. Preserve ordinary video order and do not mutate input lists.
- Local resume is a coroutine. Insert at the control-flow label so a resumed
  continuation cannot jump past the injected instruction. Leave explicit restart
  and near-end handling in place.
- At the resize-mode read in `Od/x.onMeasure`, p1/p2 already contain **viewport
  pixel dimensions**, rather than encoded MeasureSpecs. Fill screen chooses the
  existing ZOOM branch only for landscape FIT mode. Its helper checks wrapped
  Activity contexts for PiP on API 26+ and preserves unknown/non-FIT modes.
- The 15000 ms player progress timer is not the remote seek interval. The remote
  patch changes the separate 10000 ms constant in the TV controls handler.
- The player's `Z1` field is its queue, not merely a rendering list. The related
  row patch filters a local read immediately before Compose's existing null-row
  branch. It leaves the player field, earlier countdown read and finished-state
  coroutine untouched. Filter both TV remote presence reads too, so DPAD_DOWN
  cannot request focus on the hidden row. `PlayerUi` hides only the `UpNext` enum
  name; named `PlayList` and unknown types retain their original object identity.

## Settings and defaults differ from mobile

The TV adaptation uses patch-time defaults, existing TV menus and an optional
framework settings Activity. It does not inject the mobile Lurk settings screen.
Its defaults preserve the earlier TV
builds: 1080p starting quality, remembered speed, local resume, autoplay off only
when no choice is stored, 30-second remote seeking, hidden local search history,
and Home filters. **Fill screen and Hide related-video row are unselected by
default**. TV patch settings is also unselected by default. Cropping and removing
a remote navigation destination are opt-in.
Hiding the row does not hide the next-video countdown overlay or disable autoplay.

`RuntimeSettings` uses a separate `rumble_tv_patch_settings` preference file.
The common extension initializes it from Application.onCreate. Each selected
feature fills its own capability/default bridge. The Activity shows controls
only for installed quality, skip, Fill screen and related-row hooks. Stored
choices are read only if the settings patch is included; otherwise patch-time
defaults apply. Reset clears this file, not native preferences, speed or resume.
Quality Auto passes through the original resolution/adaptive values. This shared
dependency means quality and skip patches now need the extension even if selected
without the speed patch.
The entry gets the owning Activity through a typed Fragment.getActivity bridge,
so it stays in Rumble's task. The settings Activity handles legacy Back and uses
a guarded API-33 callback on newer Android versions. Keep that guard/nested helper
when targeting older TV devices; current runtime checks use Android 16.

If integrating these features into upstream, use upstream's settings/default
conventions and expose the difference clearly. The standalone build is useful
for users who want only the TV target, without the mobile bundle's dependencies.

## Validation to retain when integrating

### December 30 review and new TV features

Upstream's December 22 Home fix adds `HomeSectionDto.items` and claimed-list
filtering on mobile 3.26.0. TV 2.12.1 has no `items` field: its `videos` getter is
`l()List`, and the first of four claim CHECK_CAST List slots is the video list.
These were already hooked. Retain the ART initial-Home regression and inspect the
deferred hook; do not broaden the other three category/creator/playlist casts.

Home and other-feed list hooks are now internal dependencies shared by boosted
filtering and stream filtering. Each bridge is enabled by its own optional patch;
selecting Hide streams alone does not silently enable boosted filtering. Internal
patch vals must be initialized before same-file public vals reference them.

`StreamFilters` uses fixed-version typed bridges for DTO Video and domain
VideoEntity, unwrapping VideoSearchResult. Domain channel/title/tags/categories
are `I:String`, `O:String`, `k0:List`, `l0:ArrayList`. Category title is
VideoCategoryEntity.e or DTO VideoCategory.b(). DTO channel uses VideoSource.g(),
the same name mapped to the domain channel. Null/unknown types pass through.
Rules use the existing private preference file, default empty. The TV scope
includes channel/library pages, unlike upstream. The shared Page hook keeps keys.

`SleepTimer` binds the native player at `player/e.n0()V` (play) and unbinds that
same instance at `X()V` (reset). A weak reference avoids retaining it; a stale
reset cannot clear a newer player. Expiry runs on the main Handler and calls
`O()V`, the native pause-by-controls entry, including countdown handling. The
timer counts elapsedRealtime across manual pauses; it is not upstream's playback
time counter. It is intentionally process-local, Off initially, with no cast,
power-off, background-service or reboot scheduling. Reset clears timer/rules too.
Never add resume or seek calls to expiry. Keep both new patches optional and
their dependency on TV settings explicit.

Other-feed boosted filtering is a separate opt-in patch. `FeedFilters` recognizes
`VideoEntity.R0:BoostedEntity`, `VideoSearchResult.getVideoEntity()` and the DTO
`Video.d():Boosted`; unknown/null entries pass through. Paged feeds converge on
`Lw4/H;-><init>(IILjava/lang/Integer;Ljava/util/List;)V`. Filter the list immediately
before storing `d`, after callers have calculated keys from the original response.
Do not filter `VideoItems.c`, `VideoData.a` or category DTO lists before the native
page-size/hasMore calculations: all-promoted pages could terminate pagination.
The next key and both placeholder counts remain unchanged. The production helper
returns the original list when nothing is removed and never mutates its input.
Nonpaged `RelatedVideoData.c()` and `Video.z()` are filtered separately. Stream
variations (`Video.Q`), experiment lists, singular relatedVideo and other promotion
formats are untouched. This patch is independent of the existing Home filter and
has no runtime settings toggle.

Run `test-feed-filters-art.ps1 -Apk <patched.apk> -Serial <emulator>` with Java 21
and Android SDK 36. It uses reflection-created fixture objects in the actual APK
and checks both Page constructors, search wrappers, promoted domain/DTO entries,
mixed/null/unknown entries, native count validation and related getters. These
deterministic checks establish DEX behavior, not real signed-in account coverage.

1. Build the TV project and run `test-home-filters.ps1` plus
   `test-video-scaling.ps1`, `test-player-ui.ps1` and `test-runtime-settings.ps1`.
   These use production Java logic with fixture DTO/enum
   bridges; the scaling check also supplies minimal Android context fixtures.
2. Patch the complete TV APKM with fingerprint validation. Check both the normal
   selection and individual patches with `--exclusive`. Both UI options must
   remain absent from the default selection and apply when explicitly enabled.
3. Inspect the emitted DEX bridges and hook registers, then run on ART. Host tests
   do not establish that an injected method or enum descriptor is valid.
4. Compare FIT and ZOOM playback on the same non-16:9 video. Verify portrait
   layouts remain FIT, ordinary 16:9 playback remains usable, and controls retain
   remote focus. PiP guard logic has host coverage; real TV PiP needs device tests.
5. Test Home's initial/deferred content, online search, speed persistence, resume,
   remote seeking, and reinstalling the previous same-key APK without clearing data.
6. For the related row, compare the same video before/after, exercise repeated
   remote Down/Up presses and player menus, and test autoplay enabled as well as
   disabled. Named playlists have host coverage; verify real named playlists on
   a TV/account before claiming that end-to-end path is tested.
7. For TV settings, test D-pad entry/return, first-header Up and button Left,
   saved-choice focus, force-stop persistence, reset and actual playback effects.
   Validate settings-only and default builds so absent features are not exposed
   and omitting settings leaves patch-time defaults intact. The Activity must
   remain non-exported and outside the app launcher.

Recorded emulator checks cover Android 16 with ARM64 translation. The baseline
is under user testing on a Shield; this is not evidence for every TV, Android
version, account state or stream. Keep those limits in release notes.
