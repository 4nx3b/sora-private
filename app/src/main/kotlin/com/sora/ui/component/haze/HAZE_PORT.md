# Haze port from ArchiveTune

Source: [4nx3b/ArchiveTune](https://github.com/4nx3b/ArchiveTune) (GPL-3.0, (c) Rukamori), using
[chrisbanes/haze](https://github.com/chrisbanes/haze) 1.7.2 (Apache-2.0), the version ArchiveTune pins.

ArchiveTune does not put haze on its navigation toolbar or mini player (FloatingNavigationToolbar.kt,
MiniPlayer.kt, MiniPlayerComponents.kt, BottomSheet.kt and GlassSurface.kt contain no haze). Its haze is
the progressive top-fade blur over Home, Search and Library, fed by a `hazeSource` on each of those
screens. That is what is ported; sora's nav bar and mini player keep their acrylic chrome, so no bar
draws two blurs.

| ArchiveTune | sora |
|---|---|
| ui/screens/HomeFeedDesign.kt: `HomeTopFadeBlur`, its constants, `Local{Home,Search,Library}HazeState`, `rememberScreenHeaderHaze` | ui/component/haze/HomeTopFadeBlur.kt |

Check: `bash scripts/haze_diff.sh` prints `IDENTICAL` when the copied code matches (package and import
lines ignored).

Rule: `hazeEffect` is never placed inside a `hazeSource` subtree or inside the routed content that
MainActivity records as the app backdrop.

(This note lives here rather than in docs/, which .gitignore excludes.)

## Deviations (at the user's request)

- The dark gradient scrim that sora drew under the navigation bar (MainActivity, bottom of the screen) is
  removed, so the bottom of the screen has no haze. The bar and mini player keep only their acrylic.
- The top fade is drawn at the current tab's scroll intensity (`TopFadeHaze`/`TrackTopHaze`, after the
  copied block): 0 at rest, full after 96 dp, so it never blurs the page title while the list is at the top.
  The copied ArchiveTune block itself is unchanged.

Sora deviation: each tab (HomeScreen, SearchScreen, LibraryScaffold) draws the fade itself, between its scrolling list (the only hazeSource) and its header, so titles are never under the blur. MainActivity draws no fade.
