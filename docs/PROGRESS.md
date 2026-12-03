# Implementation progress

Updated 2026-12-03. Work is authorized by the instruction to proceed.
The approved plan and review hashes remain unchanged.

## Implemented development foundation

- Three-module Kotlin project, API 23 minimum / API 37 target, CMD build tools.
- Local audio scan/file picker and songs/folders UI.
- Media3 service/session, queue checkpoint and paused recovery implementation.
- Room library, saved lyric bytes and per-song delay.
- LRC parser, import/replacement and active-line display.
- MY dashboard, Local music, mini-player, full player and bottom queue rebuilt
  from the 8.4.1 reference. See [visual evidence](acceptance/UI_FIDELITY.md).
- Original vector controls, bounded embedded-art loading, artwork/lyric swipes.
- Basic favorite membership, title/artist search, group selection, queue append,
  play-next and removal. These do not complete the planned library milestone.
- Dedicated search, favorites, recent history, scan, settings and timer pages;
  blue drawer and inline artist/album/folder navigation. See
  [secondary-page evidence](acceptance/NAVIGATION.md) and [route map](NAVIGATION.md).
- Service-recorded listening history and service-enforced preset/custom sleep timer.
- Queue entries can be reordered in the queue sheet; the service checkpoint preserves
  the resulting order. A second built-in player skin is selectable and persisted.
- Room-backed playlists support creation, duplicate ordered entries, playback and deletion.
  The explicit v1-to-v3 migration preserves existing tracks, lyrics and queue state.
- MediaStore rescans check file readability and mark missing files unavailable without
  deleting organization; missing songs can be relinked or explicitly removed.
- Constrained data-only skin ZIP import uses staged validation and rollback. Packages
  support a manifest, colors and an optional bounded PNG background.
- A ten-band software PCM equalizer provides eight presets, custom gains and unity bypass.
  The third player page renders an audio-reactive ten-band spectrum from player PCM.
- Explicit LRCLIB and lyrics.ovh lookup can save a confirmed result for offline use.
  Local launch and playback never initiate provider requests.
- Private-use branding identifies the app as `boomtrack`. After the original key's
  password was lost, the signed 0.5.0 release moved to `org.ttpod.recreation`.
- Playlists can be renamed and their entries can be moved or removed without losing
  duplicate ordering semantics.
- A user-selected lyrics folder supports bounded sidecar LRC discovery and offline import.
- A home-screen widget exposes the current track plus play/pause and next controls through
  the existing media session.
- JSON backup/export restores playlists, favorites, selected skin, sorting and equalizer settings;
  media files remain external and missing URIs are reported during restore.
- A user-granted music folder can now be indexed recursively without copying the audio;
  its durable document grant supports later playback and rescanning.
- The active 0.6 scope adds optional YouTube search, stream playback, and audio download while keeping local music usable offline.
  Two original skin packages are published for one-tap HTTPS installation.

## Verified

- Domain tests and the 0.5.0 debug/test APK builds passed. The focused app and PCM
  processor tests passed on the connected SM-N986U1. A generated WAV played through
  the service after the Activity closed and obeyed the sleep timer.
- A new-key signed 0.5.0 release installed beside the old signed app. The Florence
  FLAC album scanned and played on the phone. Two unavailable lint tasks were excluded,
  so wider-distribution release validation remains incomplete.
- Earlier API 23 evidence remains recorded in [M1](acceptance/M1.md); current
  verification and its limits are in [0.5.0 acceptance](acceptance/VERSION_0_5_0.md).

## Open gates

The user accepted the current visual direction. The old app's saved private lyrics
and skin files need review before its removal. Current-Android coverage,
accessible large-text interaction, 10k-track scale,
long Bluetooth/screen-off listening, and measured EQ headroom/power remain.
Floating lyrics remain unimplemented. Online music is in 0.6 acceptance; signed-release download and long background behavior are still open. See [0.6.0 acceptance](acceptance/VERSION_0_6_0.md).
