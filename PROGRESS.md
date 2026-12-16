# Development progress

Phase 1 implementation includes TV launcher, focus-expanding sidebar, Xtream live login, M3U and HLS parsing, separate demo, encrypted Room cache, manual refresh, multiple sources, category filters, search, favourites, Media3 playback, channel switching, retry and Actions builds.

Local validation covers debug assembly, lint and three JVM parser tests. Device playback, remote focus, real provider authentication and signed releases still need verification.

Before scaling up, replace whole-library JSON caching and in-memory filters with paged channel queries, add provider editing/removal, background refresh and test large playlists on low-memory devices. Favourites currently match by profile, category and name.

Phase 2 remaining work includes the personalised home screen, artwork, logos, XMLTV guide, programme overlay, settings and advanced playback controls.
Phase 3 covers VOD, series, progress and watchlists.
Phase 4 follows device stability testing and includes multiview, catch-up, recording, profiles, parental controls, backup and optional integrations.
