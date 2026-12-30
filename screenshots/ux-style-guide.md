# Voice Memos-inspired UX style guide

## Product direction
Create a focused, low-friction audio workspace. The reference is Apple Voice Memos' interaction clarity, not a pixel-for-pixel iOS port. Keep Android-native behavior and Momken identity.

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
- List rows should prioritize title and date, with duration aligned consistently.
- Use subtle waveform previews only when they help identify recordings.
- Keep favorite, folder, selection, and overflow actions discoverable without crowding the row.
- Empty state should explain how to make the first recording and offer a direct record action.
- Preserve the existing two-destination bottom navigation.

### Recording
- Make the live waveform and elapsed timer the visual focus.
- Keep pause/resume and finish actions in a stable, thumb-reachable control group.
- Recording state must remain visible through text and iconography, not color alone.
- Avoid decorative metrics that compete with the timer or waveform.

### Playback
- Recording title and date above a prominent waveform/timeline.
- Scrubbing should have a large enough touch target and clear current/remaining time.
- Center the primary play/pause control; place skip-back/forward controls symmetrically.
- Playback speed belongs in a clearly labeled, discoverable secondary control.
- Keep the active playback surface visually distinct from the library without a heavy card stack.

### Trim/edit
- Use a high-contrast selected region with clear start/end handles and a visible playhead.
- Show selection duration and full recording duration.
- Primary actions must distinguish Save As from replace-original; preserve the original by default.
- Place cancel/confirm actions consistently and keep the waveform large.

### Search and organization
- Search results should use the same row anatomy as the library.
- Make favorites and folders accessible as filters/organization tools rather than competing primary navigation.
- Batch selection should expose a compact contextual action bar with clear selection count.

### Settings
- Group language, appearance, and backup/restore as separate sections.
- Keep Arabic as the default locale; verify mirrored iconography and layout in RTL.
- Use native Android system pickers for backup and restore.

## Design tokens and implementation constraints
- Continue using MaterialTheme color, typography, and shape tokens.
- Keep the white/light and dark themes legible; recording accent is reserved for recording-critical actions.
- Maintain 48dp minimum interactive targets and content descriptions for icon-only controls.
- Support font scaling and adaptive widths; do not force iOS-specific navigation or gestures.
- Use reduced-motion-aware transitions and avoid animation that obscures recording state.
- Do not add UI controls unless they are connected to a real action/state.

## Scope note
This is a design brief based on the App Store description and publicly indexed reference imagery. It is not a claim that the full set of current Apple screenshots has been downloaded or visually audited. Complete screenshot acquisition and pixel-level comparison remain pending.
