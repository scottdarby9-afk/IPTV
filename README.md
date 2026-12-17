# Luma TV

Native Android TV live player for Android 6+ (API 23). No subscription or app backend. Use only authorised content.

## Install

Download LumaTV-performance from the successful Android TV Actions run. Extract app-performance.apk and rename it app-debug.apk for the commands below. This optimised variant uses the debug key. For debugging use LumaTV-debug. On Google TV, enable developer options by selecting the OS build seven times. Enable wireless debugging, then use Android platform tools with the pairing and connection addresses displayed on the TV.

    adb pair HOST:PAIR_PORT
    adb connect HOST:DEBUG_PORT
    adb install -r app-debug.apk

On Android-based Fire TV, open My Fire TV → About and select the device name seven times if Developer Options is hidden. Enable ADB debugging, connect with adb connect HOST:5555 on a trusted LAN, accept the TV prompt and use the same install command. Disable debugging afterwards. Vega OS devices cannot run Android APKs.

## Watch

Open Settings to connect one authorised provider. Move between fields with Up and Down. Press Select to edit, then Back to dismiss the keyboard before moving on. URLs are visible on screen, including any embedded credentials. Only the separate Xtream password is masked. Use a display name and either an M3U playlist URL or an Xtream base URL, username and password. Prefer HTTPS. HTTP exposes requests to network observers. Replace provider validates the new playlist before switching. The current provider opens on startup.

## Guide

Settings → TV guide lets you select 3 or 7 days and refresh listings. For M3U, Secondary XMLTV accepts a plain or gzip XMLTV feed. Programme channel IDs must match playlist tvg-id values or the channel name when no ID is present. Embedded guide sources take priority over overlapping secondary programmes.

The local listing database refreshes when the app opens and at a local date change while running. XMLTV is loaded in batches. Xtream short listings are requested for visible channels. The selected range is a cache limit. Providers may publish less data. Saved listings remain available through a failed refresh.

Use Right and Left on a channel row to shift the guide by 30 minutes. At live time, Left opens the Luma sidebar. Select Guide, Favourites or Settings. Right returns to the grid. Provider groups are in Settings → Live TV → Categories.

Hold Select on a channel and release it to add or remove a favourite or hide the channel. Restore hidden channels under Settings → Live TV → Hidden channels. The date strip starts with Now, Today and the next two dates. Focus the dates and scroll right for later days. Choose Now to return to live time.
Press Select on a channel to tune live playback. In full screen, Up and Down switch channels. The popup shows the channel and current programme title and description where available. Select toggles it, or retries a failed stream. Back keeps the tuned stream playing with sound behind the guide header. Initial previews start muted until you tune a channel. To change this behaviour, use Settings → Playback → Keep audio in guide. Playback also controls full-screen zoom and default subtitles. Settings → Appearance controls channel logos, compact rows, the time marker and clock format. Browsing updates the channel logo and programme text without retuning. A new session starts with the first available stream. Logos come from M3U tvg-logo or Xtream stream_icon. If unavailable the header uses the channel name.
At the main guide, Back opens an exit confirmation with Stay selected. Select Stay or press Back to dismiss. Choose Exit to close Luma TV.

## Playback diagnostics

Open Settings → Diagnostics during playback or after returning to the guide. Rendered FPS estimates the rate of output buffers rendered by Media3 over the last sampling interval. Source FPS and bitrate come from stream metadata. Display refresh is the Android display rate. These measure different things. Rendered FPS does not measure guide UI smoothness or guarantee each frame reached the panel.

Buffer ahead shows playable media in seconds. Dropped frames come from the video decoder counters. Rebuffering counts buffering after playback begins, excluding initial loading. Only the three most recent completed buffering durations are shown, newest first. These counters describe the current tuning session and reset on a stream change. A dash indicates unavailable data.

## Develop

Open the project root in Android Studio with JDK 17, SDK 35 and build tools 35.0.0. Run ./gradlew assembleDebug assemblePerformance testDebugUnitTest lintDebug (gradlew.bat on Windows). Output is app/build/outputs/apk/debug/app-debug.apk.

The app module separates Compose for TV screens, Guide ViewModel with coroutine flows, Room persistence, playlist adapters and lifecycle-aware Media3 playback. Android Keystore protects cached credentials and URLs via AES-GCM. Profile names and favourite labels are ordinary database metadata. Keep secrets out of labels, reports and commits.

## Release

Set Actions secrets KEYSTORE_BASE64 (base64 signing keystore), STORE_PASSWORD, KEY_ALIAS and KEY_PASSWORD. Increment versionCode and versionName in app/build.gradle.kts before pushing a matching v* tag. CI verifies the debug build, signs the release, verifies its signature and publishes the APK with generated notes. Preserve the signing key for updates.

If installation reports incompatible signatures, use the original signing key or uninstall first (deletes local data). CI debug keys may change between runs. If playback fails check provider limits, TLS, address, device decoder support and network. Refresh expired links. Check the guide status in Settings. Clearing app data resets profiles and favourites.

## Themes

Open Settings > Appearance > Theme and press Select on a preview. Dark Teal is the default. Midnight Blue, Royal Plum, Champagne and Rosewood are also available. Each TV remembers its own choice across restarts.
