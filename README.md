# UniBrief

UniBrief is an Android RSS reader for European university news. It browses countries, universities, and department feeds from the static JSON API at <https://api-rss-feeds.unibrief.eu/>, then fetches each university's RSS/Atom feed directly and parses it on-device.

## Features

- Browse countries → universities → department/main feeds → articles
- University search and favicon logos (Google favicon service via Coil)
- RSS 2.0 / Atom parsing with Rome Tools (`media:thumbnail`, enclosures, first content image)
- Article list with formatted dates, descriptions, thumbnails, and pull-to-refresh
- In-app article reader (WebView) with Share and Open-in-browser actions
- Offline bookmarks persisted with Room
- Material 3 UI with light/dark themes and shimmer loading states

## Tech stack

- Kotlin + Jetpack Compose (Material 3), single Activity
- Navigation Compose with `NavHost` + bottom navigation (Browse / Bookmarks)
- MVVM + Repository pattern; Retrofit 2 + Gson + OkHttp
- Rome Tools RSS parser, Coil 3 image loading
- Room for offline bookmarks
- Coroutines + `StateFlow`

## API flow

1. `GET https://api-rss-feeds.unibrief.eu/countries.json` → countries (`name`, `code`, `file`)
2. Resolve the country's `file` against the base URL (e.g. `gr.json`) → universities (`name`, `short`, `domain`, `file`)
3. Resolve the university's `file` (e.g. `gr/DUTH.json`) → department feeds (`name`, `name_en`, `rss_url`, `type`)
4. Fetch `rss_url` directly from the university server and parse it with Rome

The only hardcoded URL in the app is `BASE_URL` in `ApiClient` (`https://api-rss-feeds.unibrief.eu/`); every other path is resolved from the JSON `file` values via `ApiClient.resolveUrl(...)`.

Some university JSON files are an empty array (`[]`). The Departments screen handles this gracefully with a "No Feeds Available" empty state.

## Build

Requirements: Android Studio with AGP 9.5.3, JDK 17+, Android SDK 35.

```bash
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Run on a device/emulator targeting API 29+ (`minSdk 29`, `targetSdk/compileSdk 35`).

## Notes

- `android:usesCleartextTraffic="true"` is enabled because some university feeds are HTTP-only.
- Bookmarks are stored locally only (Room); no account or sync.
