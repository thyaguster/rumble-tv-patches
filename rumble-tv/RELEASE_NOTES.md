Unofficial **AI-assisted adaptation of selected Lurk patch behavior for Rumble
Android TV 2.12.1 (build 10202)**. Prepared with OpenAI Codex; credit to
[Jordan Woodson and Lurk contributors](https://github.com/jordanwoodson/lurk-morphe-patches).
Independently maintained and experimental; not an official Lurk release.

This update adds **Hide related-video row**, an optional patch that removes the
TV player's Up Next thumbnail row and skips its remote focus target. It is
**unselected by default**, as is Fill screen. The original ten patches retain
their default selection. Enable either option explicitly when patching.

The row filter applies to UI-local queue reads only. It leaves the player queue,
playback listener, finished-state coroutine and countdown read intact. It keeps
named playlists and the next-video countdown overlay; it does not disable autoplay
or alter online search. Unknown playlist types keep their original UI behavior.

Validation: build and Android API check passed. Fingerprint validation covered
normal defaults (ten patches), the new option enabled (eleven), the option alone,
and both options together (twelve). All three host suites passed. Inspected DEX
contains exactly three UI hooks, and player/countdown code matches the prior build.

On an Android 16 emulator with ARM64 translation, the row disappeared on the same
video, repeated remote navigation and native Settings worked without a focus
error, and enabling autoplay still advanced to another video after reaching the
end. Reinstalling the default selection restored the row without uninstalling.
Named-playlist preservation has host coverage; a real signed-in TV playlist and
all device/account states have not been exercised. Shield testing remains needed.

[TV integration notes](https://github.com/thyaguster/rumble-tv-patches/blob/dev/rumble-tv/PORTING.md)
document each target, bridge, default difference and validation step for upstream
reuse. The source retains GPL-3.0 and upstream notices.

Import the `.mpp` as a local source, or add `thyaguster/rumble-tv-patches` as a GitHub
source in Morphe. Enable prerelease versions if needed. Use the complete original
TV APKM. This release distributes no APKs or signing keys. Previous releases remain
available for rollback. See the [TV README](https://github.com/thyaguster/rumble-tv-patches/tree/dev/rumble-tv)
for defaults, known limits and build instructions. `SHA256SUMS.txt` identifies the bundle.