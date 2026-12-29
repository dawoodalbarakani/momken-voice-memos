# Delivery Roadmap

## P0 — Foundation
- [x] Public repository, license, product design, and CI workflow
- [x] Kotlin + Jetpack Compose Android app skeleton
- [x] Confirm CI build on the latest source revision (unit tests, debug APK build, and artifact upload succeeded on commit `ab09e220e333ae7842142de87573a7ed52d65b75`)

## P1 — Recording core
- [x] Microphone runtime permission flow
- [x] Foreground microphone recording service
- [x] Local M4A capture and persistent notification
- [x] Pause, resume, stop, elapsed timer, and live amplitude waveform
- [x] Arabic and English notification labels and recorder error messages
- [ ] Device verification: lock screen, interruptions, Bluetooth route, storage pressure

## P2 — Library
- [x] Local recording discovery and playback
- [x] Rename, favorites, trash, restore, permanent delete, and search
- [x] Sorting by newest, oldest, name, and duration
- [x] Create folders, assign/unassign recordings, filter by folder, and preserve assignments across rename/trash/restore
- [x] Multi-select recordings for batch sharing

## P3 — Playback experience
- [x] Seek bar and live playback position
- [x] Precision playback timeline with tap/drag scrubbing and accessibility progress actions
- [x] ±15-second skip controls
- [x] Playback speed selection (0.75×, 1×, 1.25×, 1.5×, 2×)
- [x] Platform MediaSession metadata, transport controls, lock-screen/system controls, and headset media-button callbacks
- [x] Audio focus acquisition, transient-interruption pause/resume, and explicit user-pause handling
- [ ] Device verification for lock-screen and Bluetooth/headset control behavior
- [ ] Dedicated playback waveform / scrubbing visualization

## P4 — Editing
- [x] Non-destructive trim-to-copy with original preservation
- [x] Save As with a user-defined output name
- [x] Replace original with explicit confirmation and rollback-safe file replacement

## P5 — Transcription
- [ ] On-device/system transcription capability evaluation
- [ ] Transcript storage, search, and language handling

## P6 — Audio enhancements
- [ ] Silence skipping
- [ ] Noise reduction / voice enhancement evaluation

## P7 — Sharing and export
- [x] Android Sharesheet for individual and multiple active recordings using scoped FileProvider URIs
- [x] Portable ZIP backup export through Android Storage Access Framework
- [x] Streaming audio archive with versioned manifest and favorite/trash/folder metadata
- [x] Backup restore/import with archive validation, bounded staging, collision-safe names, and rollback on failed metadata installation

## P8 — Visual design system & motion
- [x] Semantic Material 3 warm light/dark themes following system appearance
- [x] Replace hard-coded UI colors with semantic color roles
- [x] Add restrained playback/library entrance transitions and spring-based record control feedback
- [x] Add persisted in-app appearance override (System / Light / Dark)
- [ ] Device review for motion, contrast, reduced-motion preferences, and RTL/LTR

## P9 — Release
- [ ] Accessibility and RTL/LTR audit
- [ ] API-level/device test matrix
- [ ] Signed APK/AAB release pipeline and store metadata

- [x] Add two-destination bottom navigation (Recordings / Search) with localized labels and a focused search destination.

- [x] Refine live recording waveform with 64-sample rolling history, peak emphasis, and accessible description

- [x] Decode recordings to bounded PCM peak envelopes and render the real waveform in the playback seek control

- [x] Cache playback waveform envelopes on disk and invalidate them when the source path, size, timestamp, or envelope resolution changes

- [x] Prune waveform cache entries for renamed, trashed, restored, or permanently deleted recordings; cap retained entries at 128 and evict oldest first

- [x] Align playback waveform bucket estimation with the decoder's output sample rate and safely ignore non-finite PCM samples.

- [x] Reduce recorder timer state publications to once per second while retaining the responsive 120 ms amplitude meter; build each bounded waveform snapshot in a single pass.

- [x] Stabilize the live recording timer with tabular numerals and add a localized semantic elapsed-time label without continuous screen-reader announcements.

- [x] Reflect the active library/search destination in the header and explicitly apply Material 3 navigation-bar system insets.

- [x] Extract the two-destination navigation bar into a testable composable and add instrumented Compose tests for selected-tab semantics and Search selection.


- [x] Add AndroidX-compatible branded splash screen and original adaptive launcher icon.
- [x] Add a localized What's New bottom sheet gated by app version and persisted locally.
- [x] Bump app version to 0.2.0 and add unit/UI coverage for What's New behavior.


- [x] Add AndroidX SplashScreen launch theme and branded microphone/waveform artwork.
- [x] Add localized What's New bottom sheet shown once per installed app version, with version-gating and Compose UI coverage.
- [x] Add an original adaptive launcher icon and Android themed-icon monochrome layer.


- [x] Replace text glyphs in recording rows with Material play, pause, selected, and unselected icons; cover icon-state selection with unit tests.


- [x] Match recording-row accessibility action labels to play/select/deselect state, and disable the primary row action for deleted recordings; add English/Arabic labels and unit tests.


- [x] Keep batch-selection mode focused by hiding individual management actions on active recording rows while preserving recovery actions for deleted recordings; add unit coverage.

- [x] Refine library hierarchy, empty-state placement, recording-card proportions, playback panel grouping, and bottom-navigation visual weight based on first real-device feedback.

- [x] Consolidate per-recording management actions into a localized overflow menu to reduce row clutter on compact phone screens while preserving all existing operations.

- [x] Improve recording-card information hierarchy with prominent titles, quieter timestamps, readable duration metadata, and a compact favorite indicator; retain management actions in the overflow menu.

- [x] Add a prominent in-panel playback play/pause control with state-aware Arabic/English accessibility labels; keep seek and speed actions grouped in the playback transport row.

- [x] Refresh Material 3 design tokens with semantic light/dark palettes, complete scalable typography, shape and spacing scales; apply shared tokens to primary library, cards and navigation.
- [x] Add unit regression coverage for spacing rhythm, palette roles and dark-surface separation.


- [x] Refine playback transport hierarchy with a high-contrast central play/pause action, balanced 15-second seek actions, and a localized speed multiplier accessibility label.


- [x] Reduce library header clutter by grouping create-folder and backup/restore utilities in a localized overflow menu with a 48 dp touch target.


- [x] Add a restrained, animated active-playback treatment to the current recording row, preserving batch-selection and Recently Deleted visual states; cover the state policy with unit tests.


- [x] Make the recording row's screen-reader action state-aware (Play / Pause / Resume), with separate localized playback wording and unit coverage.


- [x] Announce the current playback position and total duration on the waveform seek control in English and Arabic; preserve the accessible progress adjustment action and add Compose UI coverage.
