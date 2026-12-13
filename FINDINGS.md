# Bug scan findings (sora/haze-perf-accompanist)

Scope: the app is ~1,500 Kotlin files (~383k lines), so this is a structured scan, not a line-by-line read.
(A) repo-wide pattern scans over `app/src/main/kotlin/com/mochyy` (vendored `com/kyant` excluded), every hit read in context;
(B) a close read of recently changed, high-risk areas. Anything not read is marked **not checked**, never "clean".

Status: `fixed <sha>` / `intended: reason` / `not checked`.

## A. Pattern scans

| id | file:line | category | symptom | status | test or check |
|---|---|---|---|---|---|
| F1 | ui/screens/muzo/MuzoProfileScreen.kt:332 | dead control | Top-artist rows show a press effect but do nothing; `MuzoTopArtist` (muzo/MuzoSocialModels.kt:26) has no artist id, so there is no page to open | fixed (this commit): `TrackRow.onClick` is nullable (ui/design/LinerKit.kt:75), a null row passes `enabled = false`; top artists pass `null` | `grep -c 'onClick = {},' app/src/main/kotlin/com/mochyy/mochymusic/ui/screens/muzo/MuzoProfileScreen.kt` gives 0 (was 1). Device: Muzo profile > Top artists, tapping a row shows no ripple |
| F2 | modules/ModuleRegistry.kt:710 | runBlocking | One-time Muzo switch migration blocks on a DataStore read | intended: runs inside the first module load, started on the registry's IO scope in `init` (L145, L179); one read, once (`migrated_muzo`). A main-thread caller only waits if Modules opens during cold start, and then waits for the whole load, not this read | none needed |
| F3 | importer/transfer/TransferRestore.kt:104 | runBlocking | Blocking settings write during restore | intended: must finish before the database is replaced on the next line; callers run off the main thread (profiles/ProfileActions.kt:108 only hops to Main for the restart) | none needed |
| F4 | link/phone/PhoneLinkHost.kt:453, :495 | runBlocking | Blocking DataStore reads | intended: link server request threads, not the main thread | none needed |
| F5 | link/LinkControlRoutes.kt:148 | runBlocking | Blocking style read | intended: request thread, after `onMainAndWait` has returned | none needed |
| F6 | link/LinkSettings.kt:61 | runBlocking | Blocking settings read/write | intended: called from a link server thread (documented at L60) | none needed |
| F7 | ui/player/styles/SurfaceSession.kt:248 | Thread.sleep | Frame pacing sleep | intended: own worker thread `MochyModuleSurface` (L106) | none needed |
| F8 | utils/DownloadPacer.kt:54 | Thread.sleep | Token-bucket throttle sleep | intended: download I/O thread; handles interruption | none needed |
| F9 | ui/player/SongInfoRow.kt:293 | no-op click | Heart with no action | intended: `SongInfoStill`, the tutorial still where nothing plays (L257); the real row has its own like action | none needed |
| F10 | ui/screens/playlist/LocalPlaylistScreen.kt:868 | no-op click | Drag handle onClick empty | intended: handle works through `draggableHandle()` | none needed |
| F11 | ui/player/studio/MiddleEditor.kt:350 | no-op click | Studio menu button picture | intended: taps handled by the surrounding `TileTap` (L315) | none needed |
| F12 | ported/together/ui/PlayerDrawer.kt:129 | no-op click | Drawer click | intended: stops taps reaching what's behind the drawer | none needed |
| F13 | ported/together/ui/ListenTogetherChatScreen.kt:1347 | no-op click | Reaction popup click | intended: stops taps reaching the chat behind | none needed |
| F14 | ui/screens/gesture/CustomisationLivePreviews.kt:317, ui/screens/setup/onboarding/TutorialPlayer.kt | no-op click | Preview/tutorial buttons | intended: previews and tutorial | none needed |
| F15 | ui/player/namida/NamidaMenu.kt:138, ported/flamingo/FlamingoPlayer.kt | no-op click | `clickable(enabled = false)` | intended: touch blockers | none needed |
| F16 | app sources | TODO/FIXME/NotImplementedError | none found | n/a | `grep -rnE 'TODO\(|FIXME|NotImplementedError' app/src/main/kotlin/com/mochyy` is empty |
| F17 | ui/player/PlayerVolumeBar.kt:253, ported/flamingo/FlamingoPlayer.kt:3861, ui/player/bedside/BedsideWindow.kt:102, ui/player/bedside/BedsideClock.kt:120, ui/player/ipod/IpodHeader.kt:131 | receiver leak? | Flagged by a register/unregister count | intended: each register is paired with `onDispose { unregisterReceiver }` (L259, L3887, L103, L122, L138); the counter matched `unregisterReceiver` as a register too | none needed |
| F18 | aod/AodDreamService.kt:151, viewmodels/ModulesViewModel.kt:496, playback/voice/VoicePlayActivity.kt:48-56 | listener leak? | Player listener without removeListener | intended: the listener's player/controller is released (L144/L219, L524, L44/L52/L56), which drops its listeners | none needed |
| F19 | ui/player/share/song/export/SongShareExport.kt:496, ui/screens/recap/RecapShare.kt:702, discord/CanvasGif.kt:283 | listener leak? | Transformer listener without removal | intended: each Transformer is built for one export and dropped; frame renderers released (SongShareExport L207/L328) | none needed |
| F20 | ui/utils/SplashScreenExit.kt:36, playback/DownloadUtil.kt:294 | listener leak? | Listener without removal | intended: one-shot splash animator; app-lifetime download manager (release() at L634) | none needed |
| F21 | playback/PlayerConnection.kt:369 | empty catch | Position poll swallows an exception | intended: one failed poll is skipped and retried 66 ms later | none needed |
| F22 | utils/ComposeToImage.kt:83 | empty catch | Cover art load failure swallowed | intended: the share image is drawn without art instead of failing | none needed |
| F23 | app sources | `!!` on intent extras | none found | n/a | `grep -rnE 'getStringExtra\([^)]*\)!!|getParcelableExtra[^)]*\)!!|intent\.data!!'` is empty |
| F24 | ui/player/share/song/SongShareBackgroundSheet.kt:104, ui/player/share/song/SongSharePages.kt:443 | lateinit | Read before assignment? | intended: assigned synchronously from `showWithHandle` (L109, L444) before any button can be tapped; only read in onClick | none needed |
| F25 | ui/player/share/ShareLineSheets.kt:103, ui/player/share/ShareFlight.kt:54, ui/player/share/song/SongShare.kt:119 | LaunchedEffect(Unit) | Stale inputs? | intended: one-shot opening animation, one-shot flight reveal, and the sheet's lifetime; their inputs are fixed while the sheet is open | none needed |
| F26 | ui/player/share/song/SongShareSendPage.kt:267 | `!!` | `send.note!!` | intended: inside a `send.note != null` branch; state delegates can't smart-cast and only the main thread writes `note` | none needed |

## B. Close read of high-risk areas

| area | status |
|---|---|
| share/ and share/song/ incl. export/ | reviewed, none found: frameAt stops on cancel (ShareExportParts.kt L125, L140-142); GPU frame recycled only after the next capture, software buffers reused (OffscreenFrames.kt L179-206); release() frees all (L130-139); failed frames fall back to the last good one (ShareExportParts L131-136). Pattern hits F24-F26 intended |
| LyricsScreen.kt and the Accompanist ticker | reviewed (ticker only), none found: LaunchedEffect keyed on the built lyrics, so it stops on dispose; paused while the page moves. Rest of LyricsScreen not checked |
| GlassChrome, GlassChromeConfig, AppNavigation, MorphingCover, MainActivity L1090-1460 | partly checked: the chrome's per-frame recomposition found and fixed (FrostedGlass read drawGeneration in composition, bumping on every recorded frame, so the nav bar and the mini player recomposed during every scroll, page switch and the whole launch intro; the live-glass pump now reads the generation in GlassPillBackground's draw phase and composition only re-runs on discard/first-land via contentLanded — 739fc5af). The rest of the round's list is still unread |
| playback/MusicService.kt, PreloadPlanner.kt, Mp4FlacRemux.kt | not checked |
| ported/together (Listen Together) | not checked |

## Next round (priority, not yet read)

These produced most of this session's defects and are still unread, so they come first in the next scan pass:

1. Chrome: ui/component/liquid/GlassChrome.kt, GlassChromeConfig.kt, ui/player/MorphingCover.kt, MainActivity.kt L1090-1460 minus the recomposition question now answered (nav bar and mini player parity, first-frame opacity, no glassChrome/drawBackdrop inside the content appBackdrop records); AppNavigation.kt read, nothing found beyond the pump.
2. Playback: playback/MusicService.kt, PreloadPlanner.kt, Mp4FlacRemux.kt.
3. ported/together (Listen Together).
4. The rest of ui/player/LyricsScreen.kt beyond the Accompanist ticker.

## Open items from earlier plans

| item | status |
|---|---|
| Acrylic blur / Frosted glass as independent packages | done earlier (8df54c9): ui/chrome/acrylic, ui/chrome/frosted, guarded by MaterialIndependenceTest; only header comments mention the other package |
| 120 Hz share preview clock | done earlier (8df54c9): `ShareClock()` drives the playhead (ui/player/share/song/SongShare.kt:186), `HighRefreshWhileShown()` at :168 restores the previous mode on dispose |
| Existing tests and lint | not checked here (the sandbox has no Android SDK; CI runs lint in Build PR, which keeps being cancelled) |
| Private main (e08ca18c, PRs #34 and #35) merged into dev | done (b377e9f4): six conflicts resolved on dev's side (see the merge message); main's hand-written glyf reader dropped along with the raw copy of the icon face |
