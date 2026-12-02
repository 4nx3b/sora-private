# sora design system

A music library at night: soft charcoal rooms where cover art is the only bright thing. Type and spacing carry hierarchy; boxes and colour do not.

## Tokens

### Palette (ui/theme/AppPalette.kt, one source)

| Role | Dark | Pure black | Soft dark |
|---|---|---|---|
| page | #000000 | #000000 | #131417 |
| surface | #1C1C1E | #000000 | #131417 |
| field = MuzoColors.Field (tiles, cards, sheets, inputs) | #1F1F21 | #121212 | #1C1E22 |
| raised = MuzoColors.Raised (menus, pressed, higher layer) | #3A3A3C | #1E1E20 | #262930 |
| text | #FFFFFF | #FFFFFF | #E9E7E4 (15.6:1) |
| muted | #A1A1A6 | #A1A1A6 | #A4A7AE (7.9:1 on page) |
| divider | #38383A | #2A2A2C | #3A3E46 |

MainActivity sets `ActivePalette.current`; MuzoColors, SearchColors, DiscordColors, LabColors, MixItColors, GlassChromeColor and page backgrounds read it, so a mode switch recolours every screen. Pure black wins over soft dark. Accent stays the theme primary or the player's extracted colour.

### Type (ui/theme/Type.kt)
Bricolage Grotesque (300/700) for display and headings, Figtree (400/600) for text; tabular numbers for durations and counts. A font picked in Font settings overrides the default.

### Space and radius (ui/theme/Spacing.kt)
Space 4/8/12/16/24/32/48; Radius 8/12/20, concentric (inner = outer - padding). Screen gutter 16, section gap 24.

## Rules and their sources

### UI/UX Pro Max (github.com/nextlevelbuilder/ui-ux-pro-max-skill, SKILL.md priority table)
- P1 Accessibility: text contrast 4.5:1; icon-only buttons carry a label (contentDescription).
- P2 Touch: targets 44x44 or larger (48 dp on Android), 8 dp or more between targets.
- P5 Layout: no horizontal scroll at 360 dp; titles truncate with an ellipsis.
- P6 Typography and colour: body 16 with line height about 1.5; no body text under 12 sp; semantic colour tokens, no raw hex in components; no grey-on-grey.
- P7 Animation: respect reduced motion (live previews fall back to a still frame).
- P9 Navigation: predictable back, bottom nav of 5 items or fewer.

### Impeccable (impeccable.style, detector and commands)
- No cards inside cards; no coloured side-tab borders; no status-chip soup.
- One action per view: the title and the primary button must not compete.
- Pending and active states must look different.
- typeset: clear jumps between levels, one weight per heading, comfortable line length.
- polish and audit: fix contrast findings first, then hierarchy, then craft.

### Design with Intent (designwithintent.ai, principles and anti-patterns)
- Design for everyone: accessibility is not optional.
- Protect user autonomy: no dark patterns, prechecked consent, fake urgency or bait and switch.
- No dead ends: every empty state offers the next action.
- Systems over screens: change the token, not each call site.

## Deliberate exceptions
TV screens, player styles and overlays, lyrics, AOD, widgets, share images, video and artwork scrims keep their own sizes and black.

## Empty-state exceptions (Design with Intent: no dead ends)
- Loading and load-failed notes (MuzoNote in Muzo profile, friends, chat): the next step is to wait or pull to refresh, so no button is added.
- Search no-results (search, local search, Telegram search, add-to-playlist): the query field above is the next action.

## Liner notes (round 12)

The app reads like a record sleeve's inside fold: cover art leads, big left-aligned titles and hairline-divided lists carry the structure, the accent comes from the artwork.

### Sources
- UI/UX Pro Max `search.py "music streaming app dark immersive" --design-system`: dark OLED style, text at 4.5:1 or more, a single bright play accent, visible focus, respect reduced motion. Adopted.
- Same search, rejected as conflicts: the indigo/purple palette (ruled out by this direction) and Righteous + Poppins (the app already ships Bricolage Grotesque + Figtree).
- UI/UX Pro Max `--stack jetpack-compose`: stable keys in lazy lists, LazyColumn over scrolling Column, animation kept in the UI layer, minimal public UI contracts. `--domain ux`: 48 dp touch targets with 8 dp gaps.
- UI/UX Pro Max `references/pro-rules.md`: the pre-delivery checklist below.
- Impeccable anti-slop detector: no cards in cards, no coloured side stripes, no chip soup, one primary action per view; typeset (clear level jumps, one weight per heading) and polish passes.
- Design with Intent: accessibility first, no dead ends, no dark patterns.

### Tokens
- Default dark (AppPalettes.Dark): surface/page #0E0F11, field (tiles) #17191C, raised (menus, pressed) #202328, text #F2F1EE, muted #9EA2AA, divider #2A2D33, fallback accent #7FD4C1. Soft dark and pure black unchanged. Light mode unchanged.
- Type: displaySmall 34/38 Bold -0.6 for screen titles; titleLarge for section headers; titleSmall for row titles; muted bodySmall for row meta.
- Radius.cover 6 dp (default cover rounding setting 10 gives 6 dp grid covers), Radius.m 12 dp for fields, menus, chips, Radius.l 20 dp for sheet and popup tops. ScreenPadding 20 dp. Size tokens in Spacing.kt (48 dp targets, 64 dp rows, 148 dp cover tiles).

### Applied
- Bottom nav: 24x3 dp accent bar over the active tab, accent label. Behaviour and nav settings unchanged.
- Mini player: title and artist in the palette. Its fixed morph geometry is kept, and it has no song-progress line to tint (its progress value is the sheet's open fraction).
- Home, Settings, Search, Library: displaySmall screen titles in the palette text colour; Home, Library and Search section headers in titleLarge.
- Shared rows: muted palette subtitles. Sheets and popups: 20 dp corners. Dropdown menus: 12 dp corners on the raised palette colour.
- Font settings: 'Use the new default fonts' resets every role so Bricolage Grotesque and Figtree show even after a custom pick.

### Pre-delivery checklist (UI/UX Pro Max pro-rules.md)
- Touch targets 48 dp or more: pass in the kit and nav (Size.target).
- Spacing on a 4/8 dp scale: pass (Space tokens).
- Text contrast 4.5:1 or more in dark mode: pass, see measured values in the commit report.
- Visible dividers on dark surfaces: pass (divider #2A2D33 on #0E0F11).
- Pressed feedback without layout shift: pass (kit buttons scale 0.97 in a graphics layer).
- Icon-only buttons labelled: pass for the kit (contentDescription required) and the earlier a11y sweep.
- One icon style per level: not changed this round, existing icon set kept.
- Light mode parity: not applicable, light mode deliberately unchanged.

### Not done yet
- Kit in use: TrackRow for Telegram song rows (TelegramChatScreen) and the Telegram shortcut rows on Playlists (LibraryCollectionPages); SectionHeader for every title-only Home section header (HomeSectionTitle hands that case to it with Home's 36 dp inset).
- Kit trimmed: ScreenHeader, CoverTile, PrimaryButton and SheetHandle were removed unused. Screen titles live inside the glass top bars (they own height and collapse), Home covers follow the user's cover-rounding setting, and the sheet handle is drawn by BottomSheet's own drag logic. TextActionButton stays as SectionHeader's See all.
- Mini player: keeps its morph geometry. Its cover, buttons and strip height are interpolated with the full player during the open gesture (MorphEndpointsPx), so a fixed 44 dp cover, 48 dp button or Raised fill would break the morph. It has no song-progress value to draw a progress line from.
- Kept on purpose: the nav bar stays a floating glass pill, because its shape, opacity and outline come from the Navigation bar settings and module looks; a flat full-width bar would remove those options. AppSheet and AppDialog were not written: sheets share BottomSheet/PopupSheet, which now carry the 20 dp radius and palette surfaces.
- Restyled this round: Settings tiles (titleMedium titles, muted bodyMedium summaries, 12 dp soft corners), Search genre tiles (tonal fill, titleLarge names, 96 dp, 12 dp corners), default player title (26 sp headlineMedium).
