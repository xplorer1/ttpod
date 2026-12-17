# boomtrack

A private, offline-first Android music player based on the remembered TTPod 8.4.1
local-player experience. Original TTPod code, APKs and artwork are not part of the app.
The optional Discovery page searches YouTube through NewPipe Extractor and can play or
download a selected audio stream. Recommend shows an artwork-led shelf of public
YouTube search results and genre shortcuts; it is not personalized. Local listening
remains available without network.

- [Approved implementation plan](docs/IMPLEMENTATION_PLAN.md)
- [Independent plan reviews](docs/PLAN_REVIEW.md)
- [Build and run from CMD](docs/BUILD.md)
- [Implementation progress and open gates](docs/PROGRESS.md)
- [8.4.1 interface comparison and remaining differences](docs/acceptance/UI_FIDELITY.md)
- [Reference baseline](docs/REFERENCE_VERSION.md)
- [0.5.0 development acceptance and remaining work](docs/acceptance/VERSION_0_5_0.md)
- [Online music implementation plan](docs/ONLINE_MUSIC_PLAN.md)
- [Third-party dependency and license notes](docs/THIRD_PARTY.md)

Three modules: `domain` (pure Kotlin parser/state), `playback` (Media3 service),
and `app` (Views, library access and Room). The product name is boomtrack. The
release application ID is `org.ttpod.recreation`. Its replacement signing key is held
outside this repository. This repository does not claim an official TTPod affiliation.

Music can be discovered through Android MediaStore, selected as individual files,
or indexed recursively from a user-granted folder. boomtrack stores document references
and organization data; it does not copy a selected music collection into private storage.
