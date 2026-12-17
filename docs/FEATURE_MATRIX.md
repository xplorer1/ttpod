# Implementation feature matrix

Updated 2026-12-03. Implemented does not mean release accepted.
Reference evidence: [REFERENCE_VERSION](REFERENCE_VERSION.md).
Test evidence: [M1 acceptance](acceptance/M1.md).

| ID | Feature / evidence label | Milestone | Implementation / remaining acceptance |
| --- | --- | --- | --- |
| REF | 8.4.1 identity, observed/user-confirmed | M0 | Baseline captured; identity decision and queue observation pending |
| UI | Direct 8.4.1 screen reconstruction, observed/reconstructed | M2 | Main screens and secondary routes exist; effects screen gained the reference on/off control; the user accepted the current visual direction on 2026-12-03. Further exact art matching is optional. |
| BUILD | CLI project, reconstruction | M1 | Debug/release/lint passed; API 23 installed/tested; API 37 blocked by system graphics crash |
| LIB | Scan/folders/picker, platform adaptation | M1-3 | MediaStore scan, multi-file selection, folder indexing, sorting, explicit missing-file relink/removal and playlist visibility implemented; deleted files are hidden from normal browsing and rechecked on scan; grant revocation and 10k scale acceptance remain |
| PLAY | Service/session/queue, reconstruction | M1-2 | Playback/background/checkpoint tested; queue reorder implemented; single-track force-stop recovery verified paused; broader lifecycle cases remain |
| LRC | Parser/import/timeline, reconstruction | M2 | Parser/import preservation tested; sidecar discovery, corrected online search terms, full scrolling timed lyrics, line-tap seeking, highlight and delay exist; live provider availability and phone interaction acceptance remain |
| ART | Embedded art/original fallback, reconstruction | M2 | Bounded async decode implemented; artwork fixtures remain |
| ORG | Playlists/favorites/artists/albums/search | M3 | Room-backed playlists with duplicate ordered entries, rename/reorder/removal, favorites/search/history, category drill-down and song sorting implemented; 10k scale remains |
| SKIN | Classic/alternative/importer | M4 | Two built-ins, selected-color preview, constrained ZIP import, direct HTTPS download and imported-skin removal implemented; Ember and Pine are published and downloaded successfully on the connected phone; richer slots are optional. |
| DSP | PCM equalizer, reconstruction | M4 | Ten-band software presets, persistent custom gains and bit-exact bypass use the Media3 PCM path; five processor tests passed on the connected phone; response/headroom/listening/power acceptance remain |
| VIS | Stage modes, reconstruction | M4/M6 | Third player page now draws ten player-PCM frequency bands; deterministic tone/silence tests pass; live visual, landscape and fidelity acceptance remain |
| ONLINE | Lyrics/skins versus music providers | Split | Explicit lyric lookup and first-party skin downloads work. YouTube search, Media3 streaming, and M4A download are implemented and passed phone checks. Recommend uses the working public YouTube search path for an artwork-led exploration shelf; it is not a chart or personalized feed. |
| DAILY | Widget/overlay/export/accessibility | M6 | Sleep timer, home-screen playback widget and JSON organization/settings backup/restore implemented; floating overlay and full accessibility remain |
| RELEASE | Hardware/performance/signed install | M7 | New-key signed 0.5.0 installed beside the old app; Florence FLAC playback verified. Two offline-unavailable lint tasks remain excluded; old private data review and long-device acceptance remain. |
