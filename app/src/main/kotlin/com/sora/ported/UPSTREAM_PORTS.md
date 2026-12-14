# Upstream ports

Reviewed Dec 5 2026. Credits: Mochy Music (realidkroo / ryukeicii), ArchiveTune (Rukamori, GPL-3.0).
Kept here rather than in docs/, which .gitignore excludes.

## realidkroo/Mochy-Music: performance commits

| Commit | Message | Result |
|---|---|---|
| 2285291 | mix it waves load way faster | Ported as-is (all 6 files applied cleanly with git apply) |
| 3f59bbd | youtube songs start fast again | Ported: 4 Kotlin files applied cleanly; the one string in values/mochy_strings.xml applied with fuzz. No translations touched |

No other commit in the latest 50 matched perf/fast/lag/smooth/memory/ram/jank/leak/cache/lazy/startup/optimise.

## realidkroo/Mochy-Music: recent features

| Commit | Feature | Result |
|---|---|---|
| 5edfcfb | stream info follows the steered device | Not ported this round; fit in sora not assessed |
| 8df1508 | steered volume in the player menu | Not ported this round; fit in sora not assessed |
| fceecae | computer songs copy over as real files | Not ported this round; fit in sora not assessed |
| c712283 | change playback steers paired devices | Not ported this round; fit in sora not assessed |

## rukamori/ArchiveTune dev

| Commit | Change | Result |
|---|---|---|
| 67ba952 | CrossfadeHandler: mix styled transitions | Not ported this round; fit in sora not assessed |
| e78c3c7 | Theme: separate Material You and artwork dynamic colors | Not ported this round; fit in sora not assessed |
| 4c7ed7c | quickjs-kt 1.1.0 (renovate) | Not applicable as reviewed; sora's dependency not checked |

Also taken from ArchiveTune: the top-fade haze (see ui/component/haze/HAZE_PORT.md) and its Accompanist
lyrics integration pattern (lyrics-ui 1.0.19 + lyrics-core 0.4.6, see lyrics/AccompanistLyrics.kt).
