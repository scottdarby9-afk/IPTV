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

## 0.3.0 Settings, listings and preview

Replaced provider picker and demo with one active provider, replacement and optional secondary XMLTV on M3U. Added indexed persistent listings with 3/7-day limits, foreground and date-change updates, day and window navigation, a charcoal/mint translucent guide and muted live preview. The preview and full screen share a player.

Eight JVM tests passed. Lint reported zero errors and 15 warnings. Fixed a cold-start Settings crash found on Chromecast. The corrected build launched in 703 ms. Verified populated guide, Settings controls, guide refresh status and a 1920×1080 video buffer in a 384×216 preview before and after visiting Settings. Still to validate with separate feeds, actual midnight rollover and seven full days of provider data. Xtream short-guide loading is demand-driven and depends on provider limits.

## 0.4.0 Tuned video header and settings drawer

Guide focus updates programme information and channel artwork independently from the tuned stream. The header uses a larger muted live backdrop and contrast gradients. Removed generated channel numbers, provider summary, sidebar and time step buttons. Added underlined dates, a bottom-left cog and right-side Settings with Categories and Favourites.

Nine local JVM tests passed. On Chromecast verified guide launch, logo presence, full-screen playback, return to a continuing stream, navigation between guide rows and opening the settings panel. Categories opened during device testing. The final nested Back transition still needs manual confirmation. Header artwork depends on provider metadata. New sessions start on the first stream.

## 0.5.0 Docked navigation and channel actions

Added the Luma rail, remote hold menu, persistent hidden channels, 30-minute horizontal navigation and a compact scrolling date strip. Narrowed the live backdrop to the right 51% and extended the fade to the timeline. Removed the star column.

Chromecast checks covered date scrolling, timeline movement, rail focus, long-press favourite add/remove and hide/restore via Settings. Restored initial preferences and standby. Ten JVM tests passed. Debug lint had 16 warnings and no errors. Device checks used ADB remote events and accessibility state. Gradient appearance still needs visual review.

## 0.6.0 Guide audio, channel actions and settings

The initial preview is muted. After tuning, Back keeps the same audio session playing by default. Long Select opens the channel dialog on release. Added nested settings for provider, channels, guide, playback, appearance and app information. Seven preferences persist locally.

All 13 JVM tests passed. Lint had 0 errors and 18 warnings. Chromecast checks used ADB remote events. The channel menu remained open after a simulated hold. Verified Playback and Appearance navigation and compact rows across restart, then restored normal density. Android reported the same started, unmuted 48 kHz audio session before and after Back. Physical speaker output and the physical remote were not tested.

## 0.6.1 Exit confirmation

Added a confirmation at the main guide. Stay is selected initially and pressing Back again dismisses the prompt. Verified with ADB directional inputs on Chromecast that Stay and Back returned to the guide and selecting Exit returned to the launcher. Performance build, JVM tests and lint passed.

## 0.6.2 TV form navigation

Separated field navigation from editing and assigned explicit focus targets. URLs and usernames are readable. Only the password is masked. Verified on JVC UK 4K Android TV with ADB input that focus moved through the M3U fields to Connect, the keyboard opened on Select, the test URL stayed readable and the Xtream password was masked. No test provider was submitted. Performance build, unit tests and lint passed.

## 0.6.3 Playback diagnostics

Added Settings → Diagnostics with one-second Media3 samples, decoder counts, current buffer, source metadata, display refresh and rebuffer history. Measured two live snapshots on the lounge Chromecast with a 1080p HEVC stream at 50 FPS. Rendered frames increased from 987 to 1,388 with zero decoder drops or rebuffer events in that sample. This does not rule out intermittent stream stalls. The Chromecast was returned to standby. All 17 JVM tests passed. Debug lint completed with 18 warnings and no errors.

## 0.6.4 Current programme popup

Full-screen tuning and Select show the channel, live programme title and up to two lines of description over a dark gradient for 5.5 seconds. Removed navigation instructions. Lookup uses the live clock and cached guide with asynchronous fallback. All 18 JVM tests passed. Debug lint returned 18 warnings and no errors. Lounge Chromecast accessibility checks verified the programme changed after switching, matched the guide, and a description appeared on a channel with synopsis data. Gradient appearance was not visually inspected.

## 0.7.0

Added five themes across the guide, navigation, settings, diagnostics and playback overlay. Settings > Appearance > Theme shows guide previews. Verified 20 unit tests and lint (0 errors, 18 warnings). Verified the installed performance APK by SHA-256 on three TVs. Tested remote selection and cold-start persistence on the lounge Chromecast and restored Dark Teal.
