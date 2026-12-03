# boomtrack 0.5.0 development acceptance

Date: 2026-12-03. Target: TTPod 8.4.1 interface with independent local playback.

## Implemented in this increment

- Missing MediaStore rows are hidden from ordinary browsing. Manage music can locate a replacement or remove all missing records, including playlist/lyric references. Playlists continue to show unavailable entries for relinking. Scan requires media permission and checks that each MediaStore URI can be opened before restoring availability.
- Untagged `Artist - Title` filenames gain conservative display metadata, including common track-number and video-quality suffix cleanup. Real embedded tags take priority. A rescan or reimport is needed to update previously indexed names.
- Online lyric search accepts corrected title/artist terms. Timed lyrics show the whole text, scroll, follow the active line, permit line-tap seeking, and pause following briefly during manual scrolling.
- Custom ten-band equalizer gains and an effect on/off control use the existing software PCM processor. The third player page is a ten-band player-PCM spectrum.
- Skin packages can be installed from a direct HTTPS ZIP URL and removed later. Ember and Pine are published under `skins/` for one-tap download.
- Song sorting offers title, artist, folder and duration. Backup includes the new sort and effect settings.

## Verification

- `:domain:test`, `:app:assembleDebug`, `:app:assembleDebugAndroidTest`, and `:playback:assembleDebugAndroidTest` passed.
- On the connected SM-N986U1, four self-contained app integration tests passed: migration/missing cleanup, skin-import rollback, backup round-trip, and lyric-import preservation. Five playback processor tests passed, including custom-band change and bit-exact bypass.
- A generated WAV fixture was scanned and played on the phone; playback continued after the Activity closed and the sleep timer paused it. The fixture was removed afterward. The debug app was installed beside the existing signed app so its data was untouched.
- The unsigned release APK packaged with `:playback:extractReleaseAnnotations` and `:app:lintVitalRelease` excluded. Those lint tasks could not resolve missing tool artifacts; even an online retry was blocked by this environment's network permissions. This is a packaging check, not a completed release gate.
- The final 0.5.0 debug build was reinstalled on the phone, and five focused app instrumentation tests passed again, including the online-lyrics permission check.
- Ember and Pine's published URLs returned byte-identical ZIPs, and a connected-phone instrumentation test downloaded, installed, found, and removed both packages.

## Still open

- The original key could not be unlocked. A new 0.5.0 app identity and protected signing key were created; the signed app was installed beside the old copy. The old app's private lyrics and skin files are not included in JSON backup and remain there for review.
- The user accepted the current visual direction on 2026-12-03. Original effect illustrations, richer skin slots, landscape refinements and exact secondary-page art remain possible refinements, but are not a release blocker.
- Phone acceptance for lyric-line seeking, live lyric-provider checks with varied tags, accessible large-text/touch-target review, 10k-track scaling, long screen-off/Bluetooth listening, and audio headroom/power measurements remain.
- Floating lyrics remain unimplemented. Online music streaming/download remains intentionally deferred by the user.
