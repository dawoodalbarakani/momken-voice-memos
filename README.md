# Momken Voice Memos

A native Android voice recorder inspired by the interaction quality of Apple Voice Memos. Built with Kotlin and Jetpack Compose, with local-first recording and playback.

> Independent Momken product. It does not use Apple's trademarks, icons, screenshots, or proprietary assets.

## Current status

- [x] Public repository and Android project foundation
- [x] Native M4A recording with a foreground microphone service
- [x] Pause, resume, and stop recording controls
- [x] Local recording library with media-derived durations
- [x] In-app playback with pause, resume, seek, and speed controls
- [x] Media3 playback service foundation and Android media-session registration
- [ ] Connect the Compose playback UI to the service-owned MediaController (in progress)
- [x] Unit coverage for duration formatting
- [x] Trim-to-copy and rollback-safe replace-original editing
- [x] Favorites, search, and recently deleted library views
- [x] User-managed folders with persistent assignments and folder filtering
- [ ] Transcription and audio enhancements
- [x] Arabic and English localization foundation
- [ ] Full RTL/LTR accessibility and device polish

## Build

Open the project in Android Studio (JDK 17, Android SDK) and run the `app` configuration. CI runs `testDebugUnitTest` and `assembleDebug` on pushes and pull requests.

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
- Favorite state is persisted locally with Preferences DataStore and follows a recording when it is renamed, trashed, or restored.


### Folders

- Create named local folders and filter the recording library by folder.
- Assign recordings to folders or remove their folder assignment.
- Folder membership follows a recording when it is renamed, moved to trash, or restored.


### Backup export

- Create a portable ZIP backup through Android's document picker (Storage Access Framework).
- Backups stream M4A audio files and include a versioned manifest for recording names, favorite/trash state, timestamps, and folder assignments.
- Backup archives contain generated entry names rather than private device file paths.

- Restore a ZIP backup through Android's document picker; validate its versioned manifest and generated entry names before import.
- Stage archive audio in private cache, enforce per-file and total-size limits, reject duplicate/unlisted entries and path traversal, and roll back newly installed files if metadata restoration fails.
