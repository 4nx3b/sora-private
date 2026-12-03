# Design notes

## Gatefold decisions (round 24)
- Player paused state: already present. The cover scales to 0.94 and drops to 0.80 saturation when paused (MorphingCover.kt:734-737, 779), so no second paused effect was added.
- Player long press: the cover long press already opens the layout studio (BottomSheetPlayer.kt:1055, holdToStudio), so it was not repurposed for Song info. Song info stays in the player menu (NamidaMenu.kt:293-294).
- Player layout: controls sit on anchors shared by the sheet-open and lyrics animations (BottomSheetPlayer.kt:1540-1830); restructure only after a pushed branch builds green, one anchor group per commit.
- Search field stays in the shared top bar, because Library uses the same bar and Library is excluded.
- Calm motion: TitleReveal snaps to its end state when the animator scale is 0, battery saver is on, or app animations are off (Motion.kt rememberCalmMotion).
- Queue keeps its own layout: drag-reorder and the opening scroll position use list positions (QueueScreen.kt:176, 250), so a two-pane focal item in front of the list would shift them.
- Album keeps its header: PlaylistHeader is shared with the excluded playlist pages, so it does not take the two-pane layout.
- Stats uses GatefoldScaffold (title beside ranked lists at 600dp and wider); search results use CollapsingTitle.
