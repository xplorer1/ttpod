# Third-party code in online music

boomtrack uses [NewPipe Extractor v0.27.1](https://github.com/TeamNewPipe/NewPipeExtractor/releases/tag/v0.27.1) for user-initiated YouTube search and stream resolution. NewPipe Extractor is licensed under [GPL-3.0-or-later](https://github.com/TeamNewPipe/NewPipeExtractor/blob/dev/LICENSE). The dependency is obtained through JitPack at build time. boomtrack is not NewPipe, Seal, YTDLnis, or an official YouTube client.

This repository has no top-level license grant yet. The current APK is for the owner's private use. Before distributing APKs to anyone else, choose a GPL-compatible license for boomtrack, include the GPL license and dependency notices with the distribution, and make the corresponding source available. A public source repository alone is not a substitute for a license grant.

The online page does not use yt-dlp, embed NewPipe's user interface, or run a server. Other dependencies are declared in the Gradle version catalogue and build files.
