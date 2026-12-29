# Momken Voice Memos

A native Android voice recorder inspired by the interaction quality of Apple Voice Memos. Built with Kotlin and Jetpack Compose, with local-first recording and playback.

> Independent Momken product. It does not use Apple's trademarks, icons, screenshots, or proprietary assets.

## Current status

- [x] Public repository and Android project foundation
- [x] Native M4A recording with a foreground microphone service
- [x] Pause, resume, and stop recording controls
- [x] Local recording library with media-derived durations
- [x] In-app playback with pause, resume, seek, and speed controls
- [x] Media3 playback service connected to the Compose UI through a service-owned MediaController
- [x] Android media-session registration and system transport controls
- [x] Unit coverage for recording, playback state, file operations, editing, and backup archive validation
- [x] Trim-to-copy and rollback-safe replace-original editing
- [x] Favorites, search, recently deleted, sorting, and user-managed folders
- [x] Portable backup export and validated restore/import
- [ ] Transcription and audio enhancements
- [x] Arabic and English localization foundation
- [x] Material 3 light/dark theme system following Android system appearance
- [x] Semantic UI color tokens and restrained Compose motion
- [ ] Full RTL/LTR accessibility and physical-device verification

## Build

Open the project in Android Studio (JDK 17, Android SDK) and run the `app` configuration. CI runs `testDebugUnitTest` and `assembleDebug` on pushes and pull requests. The latest verified debug build is available from the [successful GitHub Actions run](https://github.com/dawoodalbarakani/momken-voice-memos/actions/runs/52581232468).

## Product decisions

See [design](docs/design.md) and [roadmap](docs/roadmap.md).

## Privacy

Recordings are stored locally in app-specific external storage. No account or network connection is required for core recording and playback. Microphone access is requested only when the user starts recording.

## License

MIT. See [LICENSE](LICENSE).

### Localization

- English and Arabic string resources are included.
- The app label and primary recording/library empty states use Android string resources.
- RTL mirroring is enabled through `android:supportsRtl`; the active system locale determines layout direction.

### Recording library

- Search recordings by title and switch between all recordings, favorites, and recently deleted.
- Rename recordings safely; invalid filename characters are replaced and duplicate names receive a numeric suffix.
- Move recordings to a private trash directory, restore them, or permanently delete them.
- Favorite state is persisted locally and follows a recording when it is renamed, trashed, or restored.

### Folders

- Create named local folders and filter the recording library by folder.
- Assign recordings to folders or remove their folder assignment.
- Folder membership follows a recording when it is renamed, moved to trash, or restored.

### Playback

- Playback is hosted by a Media3 service and exposed through Android's media session for system media controls.
- The in-app player supports seeking, ±15-second skips, and playback-speed selection.
- Physical-device checks for lock-screen, headset, Bluetooth, and interruption behavior remain on the release checklist.

### Backup export and restore

- Create a portable ZIP backup through Android's document picker (Storage Access Framework).
- Backups stream M4A audio files and include a versioned manifest for recording names, favorite/trash state, timestamps, and folder assignments.
- Restore validates archive entries and metadata before import, stages audio in private cache, enforces size limits, rejects path traversal, and rolls back newly installed files if metadata restoration fails.


## Navigation

The app uses a persistent two-destination bottom navigation bar: **Recordings** for the library and recording management, and **Search** for focused lookup across saved recordings. The search query is preserved when switching back to Search and cleared when returning to the main library.
