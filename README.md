# Bibipet History — Native Android app foundation (v1.0 / ongoing)

This is a **native Kotlin + Jetpack Compose Android project**. It is not a whole-site WebView wrapper. The app shell, navigation, cards, search controls, and media screens are native; the three media players use the existing website backend's YouTube search actions and the YouTube privacy-enhanced embedded player.

## Current implementation in this source
- Premium warm antique-brown / parchment / gold Compose design.
- Native home shell and separate navigation destinations for History Books, Historical Places, Gallery & Timeline, Research & Submit, Music Player, Video Songs Player, Video Player, App Store, and About Bibipet.
- Preserves the three separate media destinations. The non-music Video Player uses the existing `video-search` backend action and its ten allowed categories. Music and Video Songs use the existing `youtube-search` action.
- The website's existing 22 media-language choices are represented in the media screens.
- Visitor totals use the existing `public-feed` API action.
- A WorkManager background refresh runs no more frequently than Android's 15-minute periodic-work minimum. It only refreshes visitor-feed cache at present; it does not reload or navigate the current screen.
- Public publishable Supabase key only. No service-role or secret key is bundled.
- The website is not modified by this Android project.

## Important: this is not yet a complete website-parity release
The current backend contract inspected for this starter exposes visitor feed, YouTube song/video search, and App Store listing/download actions. A versioned native content API/manifest for the complete historical library, all site pages, gallery, documents, user submissions, App Store authentication and other website modules has not yet been verified or implemented. Some destinations therefore link to the existing website instead of pretending that a native implementation is complete.

**Do not publish this as the final app or claim full parity yet.** The next phase is to inventory every live website feature and its real data contract, then implement and test each native equivalent before release.

## Seamless update architecture
See `LIVE_UPDATE_CONTRACT.md`. The current worker is deliberately conservative: it refreshes a small public-feed snapshot in the background and never recreates an Activity. Full two-way live content/feature sync requires a versioned manifest and authenticated author-write API. Those backend changes have not been deployed because the existing website must remain untouched until backward-compatible endpoints and rollback are tested.

Ordinary content/media/metadata updates should not require APK replacement. Native code, permission, security, or platform capability changes may still require an official app update. Never hot-load arbitrary executable code from the website.

## Build
- Open this folder in Android Studio (Hedgehog or newer).
- Install Android SDK Platform 35 and JDK 17.
- Let Gradle sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
- Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.
- A GitHub Actions workflow is included at `.github/workflows/android-build.yml`.

## Build/test status
No Android SDK or Gradle executable is installed in the current authoring runtime, so an APK has **not** been built or device-tested here. The 25–30 MB APK target is not yet measured. Do not treat source generation as a verified release build.

## Identity
- Application ID: `in.bibipet.history`
- Version: `1.0` (versionCode 1)
- Minimum Android: 8.0 (API 26)
