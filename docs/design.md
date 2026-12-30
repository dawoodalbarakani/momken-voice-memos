# Momken Voice Memos — Product & Technical Design

## Intent

Build a high-quality Android voice memo app that reproduces the core workflows and interaction polish users value in Apple Voice Memos, while remaining an independent Momken product with original assets and branding.

## Goals

- Reliable local audio recording, including while the app is backgrounded or the screen is locked.
- Fast library browsing, playback, and basic recording management.
- Native Android behavior, accessible controls, and responsive layouts.
- Arabic and English support with correct RTL/LTR behavior.
- No account or network dependency for core recording and playback.

## Non-goals

- Copying Apple's proprietary code, icons, screenshots, or brand identity.
- Requiring cloud accounts, subscriptions, or a backend for basic functionality.
- Shipping speculative AI features before the recording and playback path is reliable.

## Approaches considered

1. **Native Android (selected):** Kotlin, Jetpack Compose, Android media APIs, and local storage. Best access to microphone lifecycle, foreground services, media routing, and platform accessibility.
2. React Native / Expo: faster shared UI iteration, but native recording lifecycle and background behavior still require custom native modules.
3. WebView/PWA wrapper: rejected because it cannot provide the required reliable background recording and native audio lifecycle.

## Architecture

- UI: Jetpack Compose, Material 3 primitives with a custom visual system.
- Audio capture: Android `MediaRecorder` initially; use `AudioRecord` only if waveform/processing requirements need PCM access.
- Background operation: foreground service with microphone service type and persistent notification.
- Playback: Android `MediaPlayer` initially; move to Media3 only if queue, advanced playback, or media-session requirements justify it.
- Storage: app-specific local audio files; metadata initially derived from file metadata and names. Add Room when folders, favorites, transcript, and durable editing metadata arrive.
- Settings: DataStore when settings are introduced.

## Core flows

1. User grants microphone permission on first recording attempt.
2. Start recording creates a unique local M4A file and starts a foreground service.
3. Stop finalizes the file and refreshes the library.
4. User selects a recording to play or pause it.
5. Later phases add rename, folders, favorites, trash/restore, editing, transcript, and sharing.

## Quality and privacy constraints

- Handle permission denial, recorder initialization failures, storage errors, and service teardown without losing an already-finalized file.
- Request notification permission on Android versions that require it; explain recording status in the persistent notification.
- Do not request broad storage access. Keep recordings in app-specific storage and use Android's share sheet for export.
- Test API levels, permission states, background transitions, and real microphone hardware before release.

## Visual direction

A restrained, calm recorder interface: warm paper-like light surfaces, charcoal dark surfaces, a muted coral recording accent, clear typography, a prominent record control, a waveform/timeline, and a compact playback surface. The Compose Material 3 design system exposes semantic light and dark color schemes and follows the Android system appearance. Components consume semantic color roles rather than isolated hex values. Motion is purposeful and brief: playback surfaces fade/expand, library rows enter with subtle fade/expand, and the record control uses a spring response when its state changes. Avoid decorative continuous motion that drains battery or distracts from recording. Use original Momken branding, not Apple assets. Layouts adapt to phone and tablet widths; Arabic is RTL and English is LTR.

## Decisions left to implementation

Use stable AndroidX versions and Kotlin/Compose compatibility at implementation time. Keep the first vertical slice small: record, stop, list, play, pause. Add abstractions only when a second implementation or real complexity appears.


## Primary navigation

A persistent Material 3 bottom navigation bar provides two primary destinations: Recordings and Search. Recording management remains in the library destination; Search presents a focused query field and matching results. Labels remain visible for clarity and accessibility in both LTR and RTL layouts. Use recognizable Material iconography for the library and search destinations, with the Material 3 selected-state indicator rather than text glyphs.


## Appearance preference

Users can choose System, Light, or Dark appearance from the palette action in the app header. The selection is persisted locally in app preferences; System follows the Android device appearance. No account or network access is involved.


## Playback timeline

The compact playback surface uses a ticked progress timeline with a high-contrast playhead. Users can tap or drag to seek; the timeline exposes progress and set-progress semantics to accessibility services. Time labels remain visible above the track, and the ±15-second controls remain available as precise alternatives.


## Live recording waveform

The live meter uses a 64-sample rolling window (roughly 7.7 seconds at the 120 ms sampling cadence), a centered baseline, rounded amplitude bars, and a distinct newest-sample accent. Paused capture uses a subdued accent so the frozen state is visually legible. The waveform exposes a concise accessibility description.


## Playback waveform

When a recording is selected, the app decodes its audio track to PCM on an IO dispatcher and reduces decoded frames into a bounded 180-bucket peak envelope. The seek control renders that actual envelope, coloring the played portion while retaining tap, drag, and accessibility seeking. If decoding is unavailable, the existing neutral timeline remains as a truthful fallback; it does not fabricate waveform data.


### Waveform cache

Decoded playback envelopes are stored as compact binary cache entries under the app cache directory. Cache identity includes the recording's canonical path, byte length, last-modified timestamp, and envelope resolution. Cache writes use a temporary file followed by rename; invalid or stale entries are ignored and regenerated. The cache contains only normalized peak values, never decoded audio samples.


Waveform cache maintenance runs when the library is refreshed. Entries whose canonical recording path is no longer present (including after rename, trash, restore, or permanent deletion) are removed. The cache retains at most 128 waveform entries and evicts the least recently written entries first. Abandoned temporary writes older than 24 hours are cleaned up without interfering with active writes.


## Recording surface feedback

The active recording header uses a restrained pulsing status dot to communicate live capture; pause switches it to a static muted indicator. The animation is scoped to the visible recording state and stops when the status surface leaves composition. The recording waveform remains data-driven and does not animate fabricated audio levels.


## Recording controls and accessibility

The pause/resume action uses a consistent 54 dp Material icon button with localized action labels, rather than platform-dependent text glyphs. The primary record/stop control exposes a localized action label and button role to accessibility services. Both actions retain clear visual state changes and touch targets at or above the 48 dp Android accessibility baseline.


The recording surface groups its live status, elapsed timer, and waveform in a rounded semantic surface container. The waveform sits on the contrasting surface role to remain visually distinct in both light and dark themes. The status pulse is composed only while recording is active; paused capture uses a static muted indicator to avoid an unnecessary continuous animation.


## Recording timer typography and accessibility

The elapsed recording timer uses tabular numerals so its width remains stable as seconds change. Its accessibility label announces the elapsed-time meaning in the active locale rather than exposing an unlabeled numeric value. The timer is not configured as a live region, avoiding a spoken announcement every second.


## Navigation context and system insets

The header subtitle reflects the active primary destination, distinguishing the recording library from search. The persistent two-destination Material 3 navigation bar explicitly consumes its recommended system window insets so its content remains clear of gesture and three-button navigation areas across Android devices.


## Primary navigation test coverage

The two primary destinations are encapsulated in a small composable with an explicit selection callback. Instrumented Compose UI tests verify that the selected destination is exposed through tab semantics and that activating Search dispatches the expected destination. The test suite uses the Compose BOM-managed UI test artifact.


## Search field interaction

The focused Search destination exposes a trailing clear action only while the query is non-empty. The action has a localized accessibility label and clears the query in one tap; an empty search field avoids presenting a redundant control.


## Launch experience and What's New

The app uses the AndroidX SplashScreen compatibility API with a short branded launch surface and an original Momken microphone/waveform mark. The launch theme hands off immediately to the app theme; it does not hold the splash screen while performing unnecessary work.

A Material 3 modal bottom sheet introduces the current release's highlights on first launch and after each app version upgrade. Dismissal (including swipe or scrim dismissal) records the displayed version locally, so the sheet is not repeated on every launch. Content and labels are localized in English and Arabic. Version gating is covered by unit tests, and the feature list/continue action are covered by Compose UI tests.

The launcher uses an original microphone-and-waveform adaptive icon. Android 13+ themed icons receive a dedicated monochrome foreground layer, while the full-color adaptive icon remains available on earlier versions. The AndroidX SplashScreen compatibility theme reuses the branded foreground and transitions directly to the app theme without an artificial hold.


## Launcher icon refresh

The launcher icon uses a pure white adaptive background with a solid black microphone/equalizer mark. The Android 13+ monochrome layer uses the same black silhouette for themed-icon rendering; the SVG source in docs/assets mirrors the white-and-black treatment. The splash screen retains its separate dark launch background.


## Recording list playback and selection icons

Recording rows use consistent Material playback icons: PlayArrow and Pause communicate playback state, while Check and RadioButtonUnchecked distinguish selected and available items during batch selection. The icons are decorative within a row that already exposes its localized click action, avoiding duplicate screen-reader announcements. State selection is isolated in a pure helper and covered by unit tests.


## Recording row action semantics

The primary recording-row action exposes an action label that matches its current behavior: play in the library, select or deselect during batch selection. Rows in Recently Deleted are not actionable through the playback surface; their restore and permanent-delete controls remain available separately. The labels are localized in English and Arabic, and the action-state mapping is covered by unit tests.


## Batch selection focus

When the library enters batch-selection mode, active recording rows hide their individual management actions so the row tap has one clear purpose: add or remove the recording from the selection. Recently Deleted rows retain restore and permanent-delete actions because those are their only row-level recovery controls. The visibility rule is isolated as a pure function and covered by unit tests.


## Visual refinement — December 2026

The library now uses a tighter horizontal rhythm and a compact title hierarchy. Empty-library feedback is anchored near the beginning of the content area rather than floating at the exact vertical center, preserving visual connection to the library controls. Recording cards use larger rounded surfaces and a clearer leading playback affordance. The active playback timeline is grouped into a dedicated rounded surface panel, separating transport controls from the recording list. The bottom navigation surface is visually quieter with reduced tonal elevation and a softly blended container, while retaining Material 3 selected-state semantics and recommended system insets.


## Recording row action hierarchy

Individual recording management actions are consolidated into a localized overflow menu, keeping the row itself focused on playback and reducing horizontal action clutter on narrow phones. The menu preserves the existing favorite, share, trim, folder, rename, and trash operations; deleted recordings expose only restore and permanent deletion. The overflow trigger has a localized accessibility description and a 44 dp visual target within the platform interactive component sizing behavior.


## Compact recording cards

Recording rows prioritize the memo title using the Material 3 title typography, keep the timestamp as secondary metadata, and align duration as the strongest trailing metadata value with the file format below it. Favorite recordings receive a small accent star beside the title without adding another action button. Management actions remain in the overflow menu to keep the row compact on narrow displays.


## Playback transport controls

The expanded playback panel now places a prominent, 52 dp play/pause control in the transport row between the seek actions. Its accessibility label changes with playback state and is localized in English and Arabic. Per-recording management remains consolidated in a localized overflow menu so the memo row is not dominated by action buttons.


## Design system refresh

The visual direction is restrained native minimalism with Apple-inspired hierarchy and motion discipline, implemented with Android Material 3 components rather than copied platform assets. The existing warm coral recording accent is retained as the brand signal.

- Semantic light surfaces use a soft neutral canvas, white content surfaces, and distinct muted secondary surfaces.
- Dark surfaces use a near-black canvas, a raised charcoal content surface, and a separate charcoal-variant layer; text and outlines have explicit semantic roles.
- The complete Material typography scale is defined in scalable sp units, so components no longer rely on unrelated default typography for unspecified roles.
- Shape tokens use a compact 6/10/16/22/28 dp progression.
- Shared spacing tokens follow a 4 dp rhythm (4/8/12/16/24/32 dp).
- Main library content now uses shared horizontal spacing, typography, card shapes, and consistent list rhythm.
- Navigation uses a solid semantic surface rather than a translucent tint that can reduce contrast over different backgrounds.
- Reduced visual noise and consistent spacing take priority over decorative effects; existing state-driven motion remains short and interruptible.


## Playback transport refinement

Playback controls use a clear visual center of gravity: a 56 dp primary-container play/pause action, balanced 15-second seek actions, and a state-dependent speed control. Transport actions preserve Material's 48 dp minimum interactive target, and the speed action announces its current multiplier in localized English and Arabic.


## Library utility actions

Secondary library operations (create folder, back up, restore) are grouped in a localized overflow menu rather than competing as three adjacent text actions above the recording list. The menu trigger has a 48 dp touch target; primary library navigation and recording selection remain directly visible.


## Active playback row feedback

The currently loaded recording receives a subtle animated primary-container tint and a filled primary playback affordance. This selection remains visible while playback is paused, while batch-selection and Recently Deleted states retain their own visual priorities. The treatment uses semantic theme colors and does not introduce synthetic waveform artwork.


## Playback row accessibility actions

The active row's action label follows the actual transport state: Play for an inactive recording, Pause while playing, and Resume while paused. This is distinct from the microphone recording controls and is localized in English and Arabic. State mapping is covered by unit tests.


## Playback timeline accessibility

The playback waveform exposes a localized screen-reader description containing the current playback time and total recording duration. Its progress range and adjustable seek action remain available, so spoken feedback reflects the same position that users can change with accessibility controls.


## Explicit library sorting

The library sort action opens a native Material 3 dropdown instead of cycling through sort modes with repeated taps. All available modes remain visible in one place, the active mode is marked with a check, and selecting an option immediately updates the list and closes the menu. The trigger retains the minimum interactive component size and uses localized option labels.


## Interface redesign — December 2026

The latest library pass shifts from stacked elevated cards to a quieter, more editorial hierarchy. The overview uses a neutral semantic surface, a compact identity row, and a separate duration metric surface; recording rows use a restrained rounded container without repeated shadow elevation. The settings sheet groups language, appearance, and backup actions into clear sections and scrolls vertically on compact screens. All existing recording, playback, backup, restore, and language actions remain connected to their original state and launchers. The layout continues to use Material 3 semantic colors and shared shape tokens so the redesign follows both light and dark themes and respects Arabic RTL / English LTR direction.


## Recording and playback surfaces

The active recording surface now gives elapsed time a clear centered typographic anchor, with recording state separated into a compact status row and a taller waveform canvas. The player surface uses the same audio identity language, pairing a GraphicEq mark with the current title and an explicit playing/paused state before the seek timeline and transport controls. These are presentation-only changes: recorder and playback service actions, seek handling, playback speed, and lifecycle ownership remain unchanged. Playing/paused labels are localized in Arabic and English.
