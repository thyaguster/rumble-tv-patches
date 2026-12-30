# TV port coverage and priorities

This compares TV release **1.1.0-dev.8** for **2.12.1 / 10202** with upstream's
**Rumble 3.26.0 catalog (51 patches, Lurk 1.31.1)**, reviewed on 2026-12-30.
The inherited mobile source remains the older snapshot; these are TV adaptations,
not an upstream merge. The fork contains 16 TV patches, with the original ten
selected by default. Fill screen, related-row hiding, TV settings, other-feed
boosted filtering, Sleep timer and Hide streams are opt-in.

Statuses describe behavior, not a line-by-line port. The TV app has different
methods, controls and layouts. Keep the AI-assistance disclosure, upstream credit
and experimental testing limits in the [TV README](README.md).

## How work is prioritized

Fix playback or remote-navigation regressions before adding features. For new
work, favor everyday TV usefulness, remote usability and a clear testable benefit.
Verify native TV behavior before duplicating a mobile patch. A proposed priority
does not promise a release date or establish that a feature is feasible.

TV settings cover quality, skip interval, Fill screen, the related-video row,
an elapsed-time sleep timer and stream-filter rules. The settings surface itself
is infrastructure rather than one of the 51 public upstream entries. Extend it
alongside new features; Home/privacy options remain patch-time.

Boosted filtering beyond Home is implemented as an optional patch for paged video
lists and related lists. It retains server next-page keys; real signed-in feeds
and physical TV behavior still need user testing.

The next work is:

1. **Stream retry/recovery.** Assess native retry first; improve recovery only
   where it adds value, preserving playback position where possible.
2. **Complete Shorts filtering.** Home is covered; assess search, channels and
   other video lists while preserving normal video results.
3. **Video statistics.** Useful when diagnosing buffering, quality and decoding
   problems on a Shield.
4. **Startup destination.** Adapt to TV destinations rather than copying the
   mobile navigation tabs.
5. **Unplayable-content and upsell filters.** Assess which cards/prompts actually
   appear in the TV build, then offer optional cleanup.
6. **Paused-screen behavior.** Confirm whether the native app already keeps the
   screen awake before implementing a change.

Chat features depend on confirming a usable TV chat surface. Touch/foldable
features and branding have less benefit for a remote-operated TV. Background
audio and audio-focus choices need separate TV behavior checks before a port.

## Complete upstream comparison

✅ Implemented TV equivalent · 🟨 Partial coverage · ⬜ Not ported ·
📺 Native equivalent, not a port · 🔎 Needs native-behavior verification ·
➖ Not targeted for this TV interface.

Priority reflects remaining TV work. **Done** means the listed TV behavior is
implemented, not that every device/account combination has been tested. Ordering
below groups useful remaining work before lower-priority or phone-specific work.

| Upstream Rumble patch | TV status | Remaining priority | Coverage / reason |
| --- | --- | --- | --- |
| Sleep timer | 🟨 Optional / partial | Later refinement | Native TV pause after 1–120 elapsed minutes, remote start/cancel/status. Keeps counting during manual pauses and resets after process restart; upstream playback-time/casting behavior is not reproduced. |
| Hide streams | ✅ Optional TV equivalent | Done | Exact channel/category names and literal title/tag keywords, ignoring case. Applies to Home/related/paged video lists including channels/library; differs from upstream's channel/library exclusions. Keeps paging keys. |
| My Feed list view | ⬜ Not ported | Later — assess layout | TV uses its own browsing layout; a list view needs a TV-specific design. |
| Force landscape | ⬜ Not ported | Low — assess native behavior | Phone orientation hooks are not copied into the TV app. |
| Hold for 2x speed | ⬜ Not ported | Low — remote design first | A hold gesture needs deliberate TV remote behavior before adapting it. |
| Black video bars | ⬜ Not ported | Low | Assess the custom TV surface before adding a color option. |
| App font | ⬜ Not ported | Low | Whole-app fonts/emoji changes follow playback and browsing features. |
| Refresh stream | ⬜ Not ported | High — assess first | Check native Retry before adding a retry/resume shortcut. |
| Hide Shorts | 🟨 Partial | High | Home section filtering exists; navigation, search, channels and other feeds are not covered by a full Shorts port. |
| Show video stats | ⬜ Not ported | Medium | Useful playback diagnostics; no TV stats overlay yet. |
| Startup tab | ⬜ Not ported | Medium | Needs TV-specific destinations rather than mobile tabs. |
| Hide premium-only videos | ⬜ Not ported | Medium | Optional removal of unplayable cards; not an access change. |
| Hide Premium upsells | ⬜ Not ported | Medium | Assess which prompts the TV UI exposes. |
| Keep screen on while paused | 🔎 Needs checking | Assess first | Native TV behavior must be confirmed before deciding a patch is necessary. |
| Block ads | 🟨 Partial | Assess other promotion formats | Video ad fetching/reporting and boosted Home cards are covered. Optional filtering handles boosted entries in paged search/channel/category/subscription/live/library and related-video lists. Other promotion formats are not covered. |
| Disable analytics | 🟨 Partial | Medium — assess gaps | TV event paths are suppressed. Upstream's granular watch-progress exception is not implemented. |
| Disable tracking SDKs | 🟨 Partial | Medium — assess gaps | Firebase/AppsFlyer paths are covered by the combined TV privacy patch; full mobile SDK parity is not claimed. |
| Remove tracking permissions | 🟨 Partial | Medium — audit gaps | Three TV advertising/attribution permissions are removed; the full upstream permission list has not been reproduced/audited. |
| Default video quality | 🟨 Partial | Later refinement | One configurable starting height applies to videos/live; separate live and metered-network preferences are missing. |
| Disable autoplay | 🟨 Partial | Later refinement | Next-video default is off, honoring saved choices. Feed-preview suppression is not ported. |
| Hide comments and related videos | 🟨 Partial | Later refinement | Optional Up Next thumbnail-row hiding exists; comments and the next-video countdown overlay remain. |
| Default playback speed | ✅ Implemented | Done | The remembered-speed patch has an initial-speed option. |
| Remember playback speed | ✅ Implemented | Done | Native TV speed selections persist across restarts. |
| Resume videos when signed out | ✅ Implemented | Done | Prefer local resume position handles signed-out playback. |
| Skip interval | ✅ Implemented | Done | Configurable remote seek step; original seek restrictions remain. |
| Don't save searches | ✅ Implemented | Done | Local history writes are suppressed and earlier local queries are hidden. |
| Hide Home sections | ✅ Implemented | Done | TV rows can be filtered by kind or exact title. |
| Fill screen | ✅ Implemented, opt-in | Done | Uses the custom TV surface's landscape ZOOM branch. |
| Remote control | 📺 Native / partial equivalent | Assess only missing mappings | Native D-pad/media controls are present. The mobile patch's full keyboard/gamepad behavior is not ported or claimed. |
| Video info while paused | 📺 Native equivalent | Low — assess differences | Native controls show title, channel and progress; upstream's separate persistent-overlay behavior is not ported. |
| Background audio | ⬜ Not ported | Later — assess native behavior | Confirm what TV playback does when leaving the app before changing it. |
| Audio interruptions | ⬜ Not ported | Later — assess native behavior | Requires TV-specific audio-focus testing. |
| Block update prompts | ⬜ Not ported | Low / conditional | No TV prompt problem has been established; assess if users encounter one. |
| Black theme | ⬜ Not ported | Low | The observed TV interface already has dark backgrounds; cosmetic refinements follow playback work. |
| Show exact counts | ⬜ Not ported | Low | Display refinement, below playback reliability and remote usability. |
| Clean share links | ⬜ Not ported | Low | Sharing is less central to the observed TV workflow. |
| Clone app | ⬜ Not ported | Low | Separate-install support is not part of the current TV bundle. |
| Rename app | ⬜ Not ported | Low | Launcher customization comes after playback features. |
| Lurk icon | ⬜ Not ported | Low | Branding is not a current TV priority. |
| Hide Join and Shop buttons | ⬜ Not ported | Low — assess TV UI | Verify which buttons are actually exposed on TV. |
| Hide tipping and Rants | ⬜ Not ported | Low — assess TV UI | Verify the relevant TV controls before porting mobile UI hooks. |
| Hide cookie notice | ⬜ Not ported | Low / conditional | No TV-specific consent-prompt adaptation has been implemented. |
| Local Premium features | ⬜ Not ported | Low / no separate port planned | Existing dedicated ad patches cover the primary overlapping TV benefit. |
| Guest chat | ⬜ Not ported | Low — needs TV chat assessment | A usable TV chat surface has not been established in our testing. |
| Chat filters | ⬜ Not ported | Low — needs TV chat assessment | No TV chat filtering implementation. |
| Chat timestamps | ⬜ Not ported | Low — needs TV chat assessment | No TV chat timestamp implementation. |
| Hide chat clutter | ⬜ Not ported | Low — needs TV chat assessment | No TV-specific chat UI filters. |
| Show deleted messages | ⬜ Not ported | Low — needs TV chat assessment | No TV chat retention implementation. |
| Hide Create tab | ➖ Not targeted | Not a current TV target | The observed TV sidebar has no mobile Create tab. |
| Player gestures | ➖ Not targeted | Not a current TV target | Touch swipes do not serve the primary remote-operated TV workflow. |
| Tabletop mode | ➖ Not targeted | Not a current TV target | Foldable-phone layouts are outside this TV build's focus. |

## Updating this page

When a TV feature is added, update its status here and the summary near the top
of the root README. Keep partial coverage explicit and leave native features
out of the port count. Use the generated TV catalog to check shipped patch names,
defaults and release version. Do not edit the inherited upstream generated patch
list to suggest that mobile features are already supported by this TV bundle.

For implementation details, see [TV integration notes](PORTING.md). For what was
actually tested and the device/account limits, see [TV README](README.md) and the
corresponding release notes.
