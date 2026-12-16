# Development progress

Phase 1 implementation includes TV launcher, focus-expanding sidebar, Xtream live login, M3U and HLS parsing, separate demo, encrypted Room cache, manual refresh, multiple sources, category filters, search, favourites, Media3 playback, channel switching, retry and Actions builds.

Local validation covers debug assembly, lint and three JVM parser tests. Device playback, remote focus, real provider authentication and signed releases still need verification.

Before scaling up, replace whole-library JSON caching and in-memory filters with paged channel queries, add provider editing/removal, background refresh and test large playlists on low-memory devices. Favourites currently match by profile, category and name.

Phase 2 remaining work includes the personalised home screen, artwork, logos, XMLTV guide, programme overlay, settings and advanced playback controls.
Phase 3 covers VOD, series, progress and watchlists.
Phase 4 follows device stability testing and includes multiview, catch-up, recording, profiles, parental controls, backup and optional integrations.

## 0.1.1 Chromecast performance

Added a non-debuggable R8 performance variant, simplified focus rendering and removed animated sidebar reflow. Local assembly, unit tests and lint passed. On a Chromecast after device-side speed compilation, cold launch took 589 ms versus 7928 ms for the original debug launch. Repeated ADB directional navigation showed 14/40 late frames, median 28 ms. Input latency remains open. Test with longer traces, a physical remote, provider data and playback before declaring smooth navigation. CI builds do not automatically apply device-side speed compilation.

## 0.2.0 Provider startup and live guide

Replaced channel search with a 90-minute guide, focus-driven details, time marker and favourites. Added saved provider startup, XMLTV parsing, gzip and short EPG requests. Tested a cold start on Chromecast with a saved provider, populated programme cells, time and duration. ADB down and up changed and restored the guide header. Seven JVM tests passed and debug lint completed with 14 warnings and no errors. Separate Xtream servers, offline guide persistence, artwork, date navigation and reminders remain unverified or pending.
