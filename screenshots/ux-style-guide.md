# Voice Memos-inspired UX style guide

## Product direction
Create a focused, low-friction audio workspace. The reference is Apple Voice Memos' interaction clarity and documented task flows, not a pixel-for-pixel iOS port. Keep Android-native behavior and Momken identity.

## Core visual principles
- Content-first hierarchy: screen title, recording identity, waveform/timeline, then contextual actions.
- Neutral surfaces with restrained elevation; use dividers and spacing before adding cards.
- One dominant recording action. Keep record/pause/stop state unambiguous in icon, label, and semantics.
- Waveform is a primary navigation/editing surface, not decoration. Maintain a clear playhead, selected trim range, and elapsed/remaining time.
- Use compact metadata: recording name, date/time, duration, favorite state.
- Keep destructive actions separated from routine playback actions and require confirmation where appropriate.
- Prefer bottom sheets for contextual actions and editing controls where they preserve recording context.

## Screen-by-screen direction

### Recordings library
- Large, clear library heading with search immediately accessible.
- List rows prioritize title and date, with duration aligned consistently.
- Use subtle waveform previews only when they help identify recordings.
- Keep favorite, folder, selection, and overflow actions discoverable without crowding the row.
- Empty state explains how to make the first recording and offers a direct record action.
- Preserve the existing two-destination bottom navigation; expose Favorites, Folders, and Recently Deleted as library scopes.

### Recording
- Make the live waveform and elapsed timer the visual focus.
- Keep pause/resume and finish actions in a stable, thumb-reachable control group.
- Support review-before-save: scrubbing the waveform should move a playhead and preview from that point.
- A detailed recording view may expand the waveform and expose more timeline detail.
- Recording state remains visible through text and iconography, not color alone.
- Recording source/mode options must show only hardware-supported choices; never imply spatial/stereo capture when unavailable.
- Do not make transcription a prerequisite for recording. If offered, it must be an optional view and disclose supported languages.

### Playback
- Recording title and date above a prominent waveform/timeline.
- Scrubbing has a large touch target and clear current/remaining time.
- Center the primary play/pause control; place skip-back/forward controls symmetrically.
- Playback speed belongs in a clearly labeled, discoverable secondary control and remains adjustable while playback is paused, so users can set a preferred rate before resuming.
- Provide a per-recording playback options sheet for supported processing. Settings are stored per recording, resettable, and non-destructive.
- Separate DSP capabilities (noise/echo enhancement, silence skipping) from basic playback. Do not show controls until functional and validated.
- Keep the active playback surface visually distinct from the library without a heavy card stack.

### Trim/edit
- Use a high-contrast selected region with clear start/end handles and a visible playhead.
- Show selection duration and full recording duration.
- Allow waveform zoom for precise selection and preview the selected range before applying.
- Distinguish Trim (keep selection) from Delete Selection (remove selection).
- Primary actions distinguish Save As from replace-original; preserve the original by default.
- Replace starts at the selected playhead and must support pause/resume.
- Place cancel/confirm actions consistently and keep the waveform large.

### Search and organization
- Search results use the same row anatomy as the library.
- Search title and metadata now; add transcript text only when transcription and timestamps are implemented.
- Selecting a transcript match should seek playback to the corresponding audio position.
- Make favorites and folders accessible as library scopes rather than competing primary navigation.
- Batch selection exposes a compact contextual action bar with selection count and Move, Share, Delete actions.
- Recently Deleted supports recovery and permanent deletion; any retention policy must be visible and configurable.

### Recording actions and export
- Contextual actions: rename, favorite, duplicate, move to folder, share/export, and delete.
- Duplicate must create an independent copy and never mutate the source.
- M4A export should be available through Android's system document picker.
- Keep ZIP backup/restore as a separate library-level safety feature.
- Advanced editable multi-track export is deferred until multi-layer recording exists.

### Settings
- Group language, appearance, and backup/restore as separate sections.
- Keep Arabic as the default locale; verify mirrored iconography and layout in RTL.
- Use native Android system pickers for backup and restore.
- Do not add cloud accounts/sync to the offline-first core without an explicit privacy and conflict-resolution design.

## Design tokens and implementation constraints
- Continue using MaterialTheme color, typography, and shape tokens.
- Keep the white/light and dark themes legible; recording accent is reserved for recording-critical actions.
- Maintain 48dp minimum interactive targets and content descriptions for icon-only controls.
- Support font scaling and adaptive widths; do not force iOS-specific navigation or gestures.
- Use reduced-motion-aware transitions and avoid animation that obscures recording state.
- Do not add UI controls unless they are connected to a real action/state.
- Keep audio effects non-destructive; original source audio must remain recoverable.

## Product capability constraints
- Apple's guide describes features whose availability depends on hardware, software version, region, and language. Do not imply parity without a tested Android implementation.
- Apple's documented transcription language list on the reviewed iOS 27 page does not include Arabic. Momken must evaluate Arabic support independently and state real device/offline limitations.
- Multi-layer recording, spatial audio, studio processing, and cloud sync are separate engineering milestones, not cosmetic UI additions.

## Source and audit
See [Voice Memos User Guide feature audit](../docs/voice-memos-user-guide-parity.md) for all 11 linked topics, implementation mapping, and review limitations.

The audit uses Apple's iOS 27 iPhone User Guide. It does not claim that every Apple screenshot was downloaded or that unavailable guide pages were reviewed.


## Visual alignment pass — December 30, 2026
- The library opens with a large, left-aligned (RTL-aware) destination title and compact search/settings actions; the oversized summary card is removed from the primary browsing path so recordings appear immediately.
- All / Favorites / Recently Deleted use lightweight text tabs with a restrained selected underline rather than a segmented filled container.
- Recording rows use a flat, divider-led list treatment with compact metadata and contextual overflow actions; selected playback remains visibly emphasized.
- The layout keeps the Momken two-destination Android navigation and centered capture control. These are deliberate platform adaptations, not claims of a pixel-identical iOS screen.
- Visual direction is based on the current Apple Voice Memos App Store listing and the iPhone User Guide interaction patterns. Complete original iPhone App Store screenshot binaries are still not present in this repository, so screenshot-by-screenshot pixel comparison remains pending.

- The trim editor now shows the source recording waveform with the selected range highlighted and clear boundary markers. Start/end values remain editable with sliders and 0.5-second fine adjustments; selection math clamps safely to the source duration.
- The trim waveform is generated through the existing bounded waveform cache, loaded off the main thread, and is not a decorative placeholder.

## Trim editor presentation

The trim workflow uses a spacious Material 3 modal bottom sheet rather than a compact alert dialog. It keeps the recording title, output-name field, cached waveform selection, start/end controls, and save/replace actions in one vertically scrollable editing surface. Destructive replacement remains a separate confirmation step; Save as copy remains the primary safe path. The sheet respects navigation-bar insets and uses full-width primary save action for comfortable touch access.

## Playback surface

The in-app player presents elapsed and total time as distinct endpoints above a taller, touch-friendly waveform timeline. The waveform remains directly scrubbable by tap/drag and exposes progress semantics for accessibility; elapsed time reflects the in-progress seek preview. Playback actions stay grouped below the timeline with a visually dominant central play/pause control and secondary skip/speed actions.


## Recording control clarity

While capture is active, the pause/resume control and stop control show localized visible labels beneath their icons. The icon buttons retain descriptive accessibility labels and comfortable touch targets; the primary circular control remains the dominant stop action. In the idle state, the existing start-recording hint remains the visible instruction, avoiding duplicate labels.

## Fresh screen architecture — December 30, 2026

The previous primary screen composition has been replaced with a new two-destination workspace:

- **Record** is the capture-first destination. It places recording state, elapsed time, live waveform, pause/resume, and stop/start in one focused surface, followed by a short recent-recordings list.
- **Library** is a separate browsing destination with search, All/Favorites/Recently Deleted scopes, folders, sorting, batch sharing, and contextual recording management.
- Playback remains available in a compact persistent player surface with waveform seeking, ±15-second navigation, and speed control.
- Settings, trim, rename, folder, delete, backup, and restore workflows remain connected to the existing repositories and platform pickers.
- Navigation, screen copy, and controls are localized in Arabic and English. The recording repository, audio services, and on-device data are retained; this is a UI rebuild, not a data migration or destructive reset.
- The new visual direction uses a quieter Material 3 surface system, clearer screen separation, larger capture focus, and compact library rows. Device-level visual and accessibility QA remains required after CI.


## Settings sheet redesign — December 30, 2026

Settings now follows the rebuilt workspace's flat, content-led visual language. Language and appearance choices are presented as full-width 52dp rows with trailing selection indicators; section separators replace stacked tinted cards. Backup and restore remain grouped under a concise explanatory heading with full-height actions. The sheet expands to its full content height, scrolls when required, respects navigation-bar insets, and retains the existing preference and SAF callbacks.
