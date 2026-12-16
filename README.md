# Luma TV

Native Android TV live player for Android 6+ (API 23). No subscription or app backend. Use only authorised content.

## Install

Download LumaTV-performance from the successful Android TV Actions run. Extract app-performance.apk and rename it app-debug.apk for the commands below. This optimised variant uses the debug key. For debugging use LumaTV-debug. On Google TV, enable developer options by selecting the OS build seven times. Enable wireless debugging, then use Android platform tools with the pairing and connection addresses displayed on the TV.

    adb pair HOST:PAIR_PORT
    adb connect HOST:DEBUG_PORT
    adb install -r app-debug.apk

On Android-based Fire TV, open My Fire TV → About and select the device name seven times if Developer Options is hidden. Enable ADB debugging, connect with adb connect HOST:5555 on a trusted LAN, accept the TV prompt and use the same install command. Disable debugging afterwards. Vega OS devices cannot run Android APKs.

## Watch

Open Providers and choose Try demo for Blender Foundation samples (Big Buck Bunny and Sintel, CC BY 3.0, via Google sample storage). Demo stays in its own profile. For Xtream use a unique profile name, base server URL including port, username and password. For M3U enter a profile and playlist URL. Prefer HTTPS. HTTP exposes requests to network observers. Refresh replaces the cached list on success. Select a saved profile to reopen it.

Use the directional pad and Select to browse groups, inspect programme details, play or save favourites. During playback use up/down for channels, Select for details or retry, Play/Pause to toggle, Back to browse.

## Guide and startup

The last provider you opened loads from the encrypted cache on startup. On upgrade, select a provider once if several non-demo profiles are stored. Use the up and down buttons for channels and left and right for programmes. Select tunes the live channel even on a future programme. The star at the end of each row toggles favourites.

The grid covers three half-hour slots in device time. Xtream requests short listings for visible channels. M3U supports tvg-id with url-tvg or x-tvg-url headers and standard Xtream get.php URLs. For a separate XMLTV or gzip feed choose Providers → XMLTV, enter the full address and save. Saving an empty field restores automatic detection. Refresh older playlists if needed. Listings are loaded online and cached in memory.

## Develop

Open the project root in Android Studio with JDK 17, SDK 35 and build tools 35.0.0. Run ./gradlew assembleDebug assemblePerformance testDebugUnitTest lintDebug (gradlew.bat on Windows). Output is app/build/outputs/apk/debug/app-debug.apk.

The app module separates Compose for TV screens, Guide ViewModel with coroutine flows, Room persistence, playlist adapters and lifecycle-aware Media3 playback. Android Keystore protects cached credentials and URLs via AES-GCM. Profile names and favourite labels are ordinary database metadata. Keep secrets out of labels, reports and commits.

## Release

Set Actions secrets KEYSTORE_BASE64 (base64 signing keystore), STORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD. Increment versionCode and versionName in app/build.gradle.kts before pushing a matching v* tag. CI verifies the debug build, signs the release, verifies its signature and publishes the APK with generated notes. Preserve the signing key for updates.

If installation reports incompatible signatures, use the original signing key or uninstall first (deletes local data). CI debug keys may change between runs. If playback fails check provider limits, TLS, address, device decoder support and network. Refresh expired links. Use demo to isolate provider issues. Clearing app data resets profiles and favourites.
