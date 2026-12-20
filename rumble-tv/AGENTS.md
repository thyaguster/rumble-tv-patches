# TV adaptation scope

This standalone TV project was requested by the fork owner. Its source layout,
fixed-version signatures and patch-time settings differ from the inherited mobile
implementation. Keep tested defaults and package targets unchanged unless asked.
Maintain the AI-assistance disclosure and upstream attribution in both READMEs.
When adding a feature, update `ROADMAP.md` and the root README's TV status and
priority tables. Mark partial coverage and native equivalents explicitly; do not
count native capabilities as ports. Prioritize the usefulness order in the roadmap,
checking for native support before duplicating a mobile feature.

For changes confined here, run `gradlew.bat buildAndroid` (or `bash gradlew
buildAndroid`) from this directory, `test-home-filters.ps1` and
`test-video-scaling.ps1`, `test-player-ui.ps1` and `test-runtime-settings.ps1`. Upstream
`bin/test-host` and mobile expected-hooks/fixture generators do not exercise this
standalone TV bundle. Test Android injection separately against the supported TV
APKM. Never commit APKs, signing keys, emulator data or decompiled app code.

For other-feed filtering, also run `test-feed-filters-art.ps1 -Apk <patched.apk>
-Serial <development-emulator>` with the new optional patch selected. It checks
actual DEX type bridges, mixed lists, empty-page next keys and related getters.

Inherited mobile publishing jobs are gated to the upstream repository. Document
any TV release process explicitly rather than invoking mobile release automation.
