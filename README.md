# TELIK Playback Lab 0.2

Independent Android and Android TV diagnostic app, adult testing only. No private TELIK sources, keys, playlists, user accounts or cloud access. Public and authorized videos only; no bypass of access restrictions. Not a child-safe player, no automatic fallback or catalogue search.

- **YT SDK**: android-youtube-player 13.1.0, official IFrame, cue exact ID, press play. Enum merges codes 101 and 150.
- **YT raw**: independent official IFrame API WebView for numeric callbacks (2,5,100,101,150,153). Use same video ID and device/network. Different origin/implementation from SDK, not guaranteed equivalent.
- **RUTUBE**: provider's official embed endpoint (standalone embed page in WebView). Paste public 32-character ID or video URL.
- **VK Video**: paste the provider's original public video_ext.php URL (not ordinary video URL). Manually confirm no login requirement, no 18+ restriction, and rights-holder source. No private access keys or generated hashes. Page loaded is NOT playback success.
- Stop or leave the app to release player. No autoplay, no downloads, no custom proxy, no TLS exceptions. Raw and SDK configurations may differ. No API credentials, madeForKids lookup, PIN or child safety certification in Lab.
- Report button shares bounded diagnostic events; no full URLs, cookies, tokens, arbitrary console output. ADB: adb logcat -s TELIK_LAB:I. Report includes public YouTube IDs; review before sharing.
- Test on phone and TOX1: same exact ID in SDK/raw and reference app, press play, note startup, audio/image, seek and at least 10 minutes; record WebView version and exact error; for RUTUBE/VK note manual visual result. Do not equate CI or page load with playback.
- Official docs: https://developers.google.com/youtube/iframe_api_reference ; https://rutube.ru/info/embed/ ; https://github.com/PierfrancescoSoffritti/android-youtube-player
- Build: Actions > Build Playback Lab; APK in artifact after successful build. Public standard Ubuntu runner; no secrets or release publishing. Local: JDK17, Android SDK36, Gradle 8.14.3; gradle :app:testDebugUnitTest :app:assembleDebug.

0.2: ready-to-run public test fixtures from official YouTube Masha and the Bear and RUTUBE Soyuzmultfilm pages, plus YouTube documented API sample. These URLs are catalogue fixtures only; embedding and playback not verified. Choose a preset, then press play inside the provider controls. Title search is not supported. VK still requires a provider-issued public embed URL. Debug signing keys may vary between CI builds; uninstall ONLY the lab if Android reports signature mismatch (lab data will be lost).
