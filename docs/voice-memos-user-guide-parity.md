# Voice Memos — iPhone User Guide feature audit

**Reference edition:** Apple iPhone User Guide, iOS 27  
**Primary section:** [Voice Memos](https://support.apple.com/guide/iphone/play-it-back-iphebbd067ce/27/ios/27)  
**Purpose:** Translate the documented product behavior into an Android implementation plan for Momken Voice Memos. This is a functional reference, not a request to copy Apple's assets or proprietary UI.

## Official guide pages reviewed

1. [Make a recording](https://support.apple.com/guide/iphone/make-a-recording-iph4d2a39a3b/27/ios/27)
2. [View a transcription](https://support.apple.com/guide/iphone/view-a-transcription-iph00953a982/27/ios/27)
3. [Play it back](https://support.apple.com/guide/iphone/play-it-back-iphebbd067ce/27/ios/27)
4. [Add a second layer](https://support.apple.com/guide/iphone/add-a-second-layer-to-a-recording-iphfefa3252b/27/ios/27)
5. [Export a recording to Files](https://support.apple.com/guide/iphone/export-a-recording-to-files-iph831c37815/27/ios/27)
6. [Edit or delete a recording](https://support.apple.com/guide/iphone/edit-or-delete-a-recording-iphc9bdaee83/27/ios/27)
7. [Keep recordings up to date](https://support.apple.com/guide/iphone/keep-recordings-up-to-date-iph38b91c7af/27/ios/27) — iCloud sync across signed-in iPhone, iPad, and Mac when Voice Memos is enabled in iCloud settings.
8. [Organize recordings](https://support.apple.com/guide/iphone/organize-recordings-iph73bfaba07/27/ios/27)
9. [Search for or rename a recording](https://support.apple.com/guide/iphone/search-for-or-rename-a-recording-iph0e546e6ec/27/ios/27) — search by part/all of the recording name or transcript text; rename from the recording title.
10. [Share a recording](https://support.apple.com/guide/iphone/share-a-recording-iph3d6dc359/27/ios/27)
11. [Duplicate a recording](https://support.apple.com/guide/iphone/duplicate-a-recording-iphbda915db2/27/ios/27)

All 11 Voice Memos topics are now covered using the official guide pages or indexed official Apple Support content. The two pages that initially returned access errors were verified through Apple's indexed regional guide results.

## Functional behavior extracted from the guide

### 1. Recording
- Start and stop a basic recording; support built-in, headset, and supported external microphones.
- Advanced capture pauses and resumes within one recording.
- Show a live waveform and elapsed time; expand the waveform for a more detailed recording view.
- Allow scrubbing the waveform to preview a point before saving.
- Name recordings manually; Apple can optionally use location-based names.
- Recording modes documented by Apple: Mono, Stereo, and Spatial Audio, with device-dependent availability.
- Input processing options include Voice Isolation and Wide Spectrum where supported.
- iCloud can synchronize recordings across signed-in Apple devices when enabled.

**Momken mapping:** foreground recording service, pause/resume, waveform and elapsed timer are implemented. Manual rename exists. External input routing should be validated on devices. Mono/stereo capture selection, system voice-isolation modes, spatial capture and cloud sync are not assumed to exist. Keep the core recorder offline-first.

### 2. Transcription
- Transcription can be viewed during recording or after recording.
- Live transcript view temporarily replaces the waveform and highlights the current word.
- Users can view, select, and copy part or all of a transcript.
- Search can match both recording titles and transcript text; selecting a transcript match seeks the playhead to that point.
- Apple's documented transcription language/device availability is limited and region-dependent; Arabic is not in the language list on the reviewed page.

**Momken mapping:** transcript storage, transcript viewer, copy actions, transcript-aware search, and word-to-audio timestamps are not yet part of the known implementation. Treat Arabic transcription as a separate capability requiring a verified Android/on-device speech engine and explicit language availability; do not promise it based on Apple's feature.

### 3. Playback
- Play, pause, seek by dragging the playhead, and skip backward/forward by 15 seconds.
- Playback speed is adjustable per recording.
- Enhance Recording reduces background noise and echo for Mono/Stereo recordings.
- Skip Silence analyzes Mono/Stereo recordings and skips gaps.
- Studio Sound is a Spatial Audio-only effect with an adjustable strength.
- Playback options are persisted per recording and do not modify the source recording; options can be reset.

**Momken mapping:** Media3 playback, seeking, ±15-second skips, speed, and system media controls exist. Per-recording playback-option persistence, Enhance, Skip Silence, Studio Sound, and Reset Playback Options need implementation or explicit deferral. Effects must be non-destructive and never silently rewrite the source file.

### 4. Layered recording
- On supported Apple devices, a vocal layer can be recorded over an instrumental track.
- The two layers can be mixed with a layer-mix control or separated for independent editing/playback.
- The guide documents compatibility and limitations: only the first layer supports transcription and stereo/Spatial Audio recording; the layered container differs from the flattened M4A export.

**Momken mapping:** multi-track/layered recording is not implemented. It is a major separate audio-engine project, not a UI-only addition. Defer until track synchronization, mix rendering, persistence, editing, export, and recovery are designed and tested.

### 5. Export and sharing
- Export to Files defaults to M4A; layered content is flattened and Spatial Audio becomes stereo.
- Editable sharing can preserve effects/layers in a compatible container; rendered sharing produces one mixed M4A.
- One or multiple recordings can be shared through system destinations.

**Momken mapping:** Android Sharesheet/FileProvider, M4A files, and ZIP backup/restore exist. Add explicit export-to-SAF where useful and ensure batch share works. Advanced editable multi-track export is dependent on future layered recording.

### 6. Editing
- Trim handles define a selection; zooming the waveform enables more precise edits.
- Preview the selected range before applying.
- Trim keeps the selected portion; Delete removes the selected portion.
- Save can overwrite the original or create a new recording.
- Replace starts recording at the playhead and can pause/resume; save can replace the original or create a new copy.
- Deletion moves recordings to Recently Deleted; Apple retains them for 30 days by default, with a configurable retention period and recovery/permanent-delete actions.

**Momken mapping:** trim-to-copy and explicitly confirmed replace-original with rollback-safe file operations exist. Trash, restore, and permanent delete exist. Validate trim selection preview and add waveform zoom/selection clarity. A configurable auto-purge retention policy is not yet confirmed.

### 7. Sync
- Voice Memos synchronizes recordings automatically across iPhone, iPad, and Mac signed in to the same Apple Account when Voice Memos is enabled under iCloud settings.

**Momken mapping:** no account or cloud dependency is part of the current product contract. Prioritize reliable local persistence, user-controlled ZIP backup/restore, and safe migration. Do not add cloud sync without a separate privacy, conflict-resolution, and account design.

### 8. Organization
- Favorites are available as a dedicated grouping.
- User-created folders organize related recordings.
- Smart folders include Favorites, Recently Deleted, and Apple Watch recordings.
- Multiple recordings can be selected and moved to folders; folders can be created, deleted, and reordered.

**Momken mapping:** favorites, folders, trash, sorting, and batch selection exist. Confirm multi-select move behavior and expose Favorites/Trash as clear library destinations without overcrowding the two-tab navigation.

### 9. Search and rename
- Search accepts all or part of a recording name and can also match words/phrases in a transcript.
- Rename is available by opening a recording and editing its title.

**Momken mapping:** title search exists. Transcript search is a future capability tied to transcription. Manual rename must remain easy to discover from the recording detail/actions.

### 10. Duplicate
- A recording can be duplicated; the copy appears beneath the original and receives a copy suffix.
- The duplicate can be renamed and edited independently.

**Momken mapping:** Duplicate is now exposed in the recording overflow menu. The repository copies the source audio into a collision-safe “copy” filename, preserves the source modification timestamp, and leaves the original untouched. Unit tests cover byte preservation and refusal to overwrite an existing destination.

## Current parity snapshot

| Capability | Current known project state | Next action |
|---|---|---|
| Basic recording + foreground capture | Implemented | Validate input devices and interruptions |
| Pause/resume + live waveform | Implemented | Keep status and controls accessible |
| Mono/stereo/spatial selection | Not confirmed | Assess supported Android recording formats |
| Playback, seek, ±15s, speed | Implemented | Persist speed/options per recording |
| Enhance / Skip Silence / Studio Sound | Not implemented | Research viable non-destructive DSP |
| Live/post-recording transcript | Not implemented | Evaluate offline Arabic-capable transcription |
| Transcript search and word seek | Not implemented | Depends on transcript timestamps |
| Trim and Save As | Implemented | Improve zoom, selection preview and feedback |
| Replace original safely | Implemented | Keep explicit confirmation and rollback |
| Trash / restore / permanent delete | Implemented | Consider configurable retention |
| Favorites / folders / sorting | Implemented | Verify batch move and discoverability |
| Search titles | Implemented | Transcript search when available |
| Share M4A / ZIP backup | Implemented | Verify SAF export and batch share |
| Duplicate | Implemented with independent file copy | Keep source-preservation regression tests |
| Multi-layer recording and mixing | Not implemented | Defer as a separate audio-engine milestone |
| Cloud sync | Intentionally absent | Preserve offline-first product contract |

## UX and architecture requirements derived from the guide

1. Keep recording, playback, editing, and organization as distinct task states with a clear return path.
2. Treat waveform interaction as functional: scrub, preview, select, zoom, and show playhead/selection state.
3. Persist playback options per recording and make their non-destructive behavior explicit.
4. Keep original audio safe by default; destructive replacement requires explicit confirmation and rollback-safe storage operations.
5. Provide contextual actions for rename, favorite, duplicate, share/export, move, and delete.
6. Search should evolve from title-only to title + transcript when transcription is implemented.
7. Keep all essential capture/playback functions offline. Optional intelligence features must disclose language/device constraints and work without blocking the recorder.
8. Maintain Arabic-first localization, correct RTL layout, accessible semantics, 48dp touch targets, and Android-native navigation.
9. Use Jetpack Compose and Material 3; borrow interaction principles, not Apple's exact visual assets, icons, or screen compositions.

## Review limitations
- Two article pages initially returned access errors in the page reader; their contents were verified from Apple's indexed regional support pages instead.
- The feature mapping reflects current project context and should be revalidated against the branch before treating each row as a source-code audit.
