# PlayPulse

PlayPulse is an Android live-events and IPTV player built with Kotlin, Jetpack Compose and Material 3 Expressive. It brings live sports and entertainment events together with a full media player, playlist support, search, library and profile features.

## Features

- **Live TV**: built-in live channel categories (sports, India, news, movies, kids and more) with searchable channel lists and multiple stream sources per channel.
- **Live Events**: a curated feed of live sports and entertainment events with categories, team artwork, event details and multiple stream sources per event.
- **Feed picker**: choose from every available source for an event, including ClearKey DRM streams, and zap between feeds in the player.
- **IPTV player**: M3U playlists, Xtream Codes logins, XMLTV guide, favourites, categories and search.
- **Cinema library**: movies, series, Stremio addons, downloads, multi-view and picture-in-picture.
- **Material 3 Expressive**: dynamic title palettes, breathing backdrop, dark/light/AMOLED themes and 20 languages.
- **Phone and TV**: phone UI plus a TV variant.

## Build

Requirements: JDK 21 and Android SDK platform 37.2.

```bash
echo "sdk.dir=$ANDROID_HOME" > local.properties
./gradlew :app:assemblePhoneRelease
```

The universal APK is written to `app/build/outputs/apk/phone/release/app-phone-universal-release.apk`.

CI builds and publishes releases on every push and tag via GitHub Actions.

## License

GPL-3.0. See [LICENSE](LICENSE). This project is based on free software licensed under the GNU General Public License v3; modified files retain their original license terms. It ships with no bundled media content.
