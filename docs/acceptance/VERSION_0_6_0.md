# boomtrack 0.6.0 online music acceptance

Date: 2026-12-03. Device: connected Samsung Android phone `R5CN709TCBB`.

## Observed

- NewPipe Extractor v0.27.1 compiled in debug and minified release with core-library desugaring and Rhino R8 rules.
- The focused Android instrumentation probe returned YouTube search results and an HTTPS audio stream.
- In a debug APK, searching for Florence + The Machine / Shake It Out returned results. Tapping Play created a Media3 session in `PLAYING` state with advancing position. Tapping Download saved a 4.3 MB M4A file in `Music/boomtrack`; the in-app status reported completion.
- A v2-key-signed 0.6.0 APK installed in place over the existing signed 0.5.0. The signed 0.6.0 UI returned search results, and its Media3 session entered `PLAYING` with advancing position for the selected result.
- The signed UI identified an existing download and asked before downloading a duplicate. Confirming produced a second M4A; the extra test copy was removed, and Manage Music removed its one unavailable library entry. A fresh scan showed 29 songs. The original 4.3 MB download remains in `Music/boomtrack`.
- Temporary debug and instrumentation packages were uninstalled; only `org.ttpod.recreation` remains.
- Domain queue tests pass, including filtering remote streams from persisted local queues and remapping the current index and shuffle order.

## Still open

- Backgrounded/cancelled download, process-kill cleanup, offline replay of the downloaded file, long screen-off operation, and Bluetooth online playback have not been observed yet.
- The current local-player screen does not show remote artwork or synced lyrics. YouTube search is available; YouTube Music is not a separate documented extractor service.
- `:playback:extractReleaseAnnotations` and `:app:lintVitalRelease` remain excluded from the signed build because their artifacts are unavailable in the current SDK cache. Run full lint before broader distribution.
