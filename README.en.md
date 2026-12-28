<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="128" height="128" alt="YummyTV logo" />
</p>

<h1 align="center">YummyTV</h1>

<p align="center">
  An unofficial <a href="https://yummyani.me/">YummyAnime</a> client for Android TV, Android, and iOS.<br/>
  Native UI, built-in player, library, subscriptions, and remote-friendly TV navigation.
</p>

<p align="center">
  <a href="README.md">Русский</a> · <a href="README.en.md">English</a>
</p>

<p align="center">
  <a href="https://github.com/Helandy/YummyTV/releases/latest">
    <img alt="Download" src="https://img.shields.io/badge/Download-2ea44f?style=for-the-badge" />
  </a>
  <a href="https://github.com/Helandy/YummyTV/releases/latest">
    <img alt="Latest release" src="https://img.shields.io/github/v/release/Helandy/YummyTV?style=for-the-badge" />
  </a>
  <a href="https://github.com/Helandy/YummyTV/releases">
    <img alt="Total downloads" src="https://img.shields.io/github/downloads/Helandy/YummyTV/total?style=for-the-badge" />
  </a>
  <a href="https://github.com/Helandy/YummyTV/stargazers">
    <img alt="GitHub stars" src="https://img.shields.io/github/stars/Helandy/YummyTV?style=for-the-badge" />
  </a>
</p>

<p align="center">
  <img alt="Android" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white" />
  <img alt="Android TV" src="https://img.shields.io/badge/Android%20TV-supported-4285F4?style=flat-square&logo=androidtv&logoColor=white" />
  <img alt="iOS" src="https://img.shields.io/badge/iOS-16.0%2B-000000?style=flat-square&logo=apple&logoColor=white" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" />
  <img alt="Media3" src="https://img.shields.io/badge/Player-Media3%20%2F%20ExoPlayer-orange?style=flat-square" />
</p>

---

> [!TIP]
> 💬 App community on Telegram: [@etozhesandy_dev](https://t.me/etozhesandy_dev) — news, updates,
> and discussion.

> [!IMPORTANT]
> 💼 Open to work: [@Etozhesandy](https://t.me/Etozhesandy) (Android, Compose, Kotlin).
> Please don't message there with app questions — use
> [Issues](https://github.com/Helandy/YummyTV/issues) instead.

## What is YummyTV?

**YummyTV** is a native app for watching anime from YummyAnime on Android TV, Android, and iOS.
The project includes two separate experiences: a TV-first interface for Android TV / set-top boxes
and a mobile interface for smartphones.

Beyond streaming, the built-in player, and the library, the app includes community features
(comments, reviews, news, bloggers), social features (profiles, user search, direct messages), and
episode downloads for offline viewing.

On TV, the app is designed for remote control, D-pad navigation, and large UI elements. On mobile,
it supports bottom navigation, player gestures, and Picture-in-Picture.

<p align="center">
  <a href="https://github.com/Helandy/YummyTV/releases/latest"><b>Download</b></a>
  ·
  <a href="#screenshots"><b>Screenshots</b></a>
  ·
  <a href="#features"><b>Features</b></a>
  ·
  <a href="docs/README.md"><b>Documentation</b></a>
</p>

---

## Screenshots

### Android TV

<div align="center">
<table align="center">
  <tr>
    <td align="center"><b>Home</b></td>
    <td align="center"><b>Title details</b></td>
  </tr>
  <tr>
    <td align="center"><img src="site/screenshots/tv/home.webp" width="420" alt="Home" /></td>
    <td align="center"><img src="site/screenshots/tv/details.webp" width="420" alt="Title details" /></td>
  </tr>
  <tr>
    <td align="center"><b>Episodes</b></td>
    <td align="center"><b>Viewing order</b></td>
  </tr>
  <tr>
    <td align="center"><img src="site/screenshots/tv/episodes.webp" width="420" alt="Episodes" /></td>
    <td align="center"><img src="site/screenshots/tv/viewing-order.webp" width="420" alt="Viewing order" /></td>
  </tr>
  <tr>
    <td align="center"><b>Catalog</b></td>
    <td align="center"><b>Library</b></td>
  </tr>
  <tr>
    <td align="center"><img src="site/screenshots/tv/catalog.webp" width="420" alt="Catalog" /></td>
    <td align="center"><img src="site/screenshots/tv/library.webp" width="420" alt="Library" /></td>
  </tr>
  <tr>
    <td align="center"><b>Collections</b></td>
    <td align="center"><b>Schedule</b></td>
  </tr>
  <tr>
    <td align="center"><img src="site/screenshots/tv/collections.webp" width="420" alt="Collections" /></td>
    <td align="center"><img src="site/screenshots/tv/schedule.webp" width="420" alt="Schedule" /></td>
  </tr>
</table>
</div>

<p align="center">
  <b>Player</b><br/>
  <img src="site/screenshots/tv/player.webp" width="640" alt="TV player screen" />
</p>

### Mobile (Android / iOS)

<div align="center">
<table align="center">
  <tr>
    <td align="center"><b>Home</b></td>
    <td align="center"><b>Title details</b></td>
    <td align="center"><b>Title information</b></td>
  </tr>
  <tr>
    <td align="center"><img src="site/screenshots/mobile/home.webp" width="260" alt="Home" /></td>
    <td align="center"><img src="site/screenshots/mobile/details.webp" width="260" alt="Title details" /></td>
    <td align="center"><img src="site/screenshots/mobile/title-info.webp" width="260" alt="Title information" /></td>
  </tr>
  <tr>
    <td align="center"><b>Voice tracks</b></td>
    <td align="center"><b>Catalog</b></td>
    <td align="center"><b>Community</b></td>
  </tr>
  <tr>
    <td align="center"><img src="site/screenshots/mobile/voices.webp" width="260" alt="Voice tracks" /></td>
    <td align="center"><img src="site/screenshots/mobile/catalog.webp" width="260" alt="Catalog" /></td>
    <td align="center"><img src="site/screenshots/mobile/community.webp" width="260" alt="Community" /></td>
  </tr>
  <tr>
    <td align="center"><b>Downloads</b></td>
    <td align="center"><b>Profile</b></td>
    <td align="center"><b>Player settings</b></td>
  </tr>
  <tr>
    <td align="center"><img src="site/screenshots/mobile/downloads.webp" width="260" alt="Downloads" /></td>
    <td align="center"><img src="site/screenshots/mobile/profile.webp" width="260" alt="Profile" /></td>
    <td align="center"><img src="site/screenshots/mobile/player-settings.webp" width="260" alt="Player settings" /></td>
  </tr>
</table>
</div>


<p align="center">
  <b>Player</b><br/>
  <img src="site/screenshots/mobile/player.webp" width="640" alt="Mobile player screen" />
</p>

---

## Features

### Interface

- 📺 Separate interfaces for Android TV and Mobile (Android / iOS).
- 🎮 Remote, D-pad, and touch navigation.
- 🏠 Home screen with collections and quick continue watching.
- 🔎 Catalog search with filters (genre, type, status, year, season, rating, sorting), plus search by
  studio and director.
- 🏆 Top anime series and movies, and the episode release schedule.
- 🖼️ Poster and screenshot viewer inside the app.

### Library and account

- 🔐 YummyAnime account login.
- 📚 Library sections: continue watching, favorites, watching, planned, completed, postponed, and
  dropped.
- 🔔 Subscriptions for new episodes from selected voice-over teams, with a prompt to subscribe to
  ongoing titles.
- ⭐ Favorites, user lists, and ratings.
- 📄 Title page: description, ratings, episodes with titles, trailers, similar titles, viewing order,
  screenshots, collections, and a countdown to the next episode.

### Community and social

- 💬 Comments with replies, sorting, voting, and spoiler hiding.
- 📝 Title reviews with ratings, reactions, and moderation status.
- 📰 Site news and publications, plus blogger videos with subscriptions.
- 👤 User profiles, search, friends, and direct messages (on mobile).

### Downloads and offline

- ⬇️ Download episodes for offline viewing, a download manager, and MP4 export (on mobile).

### Player

The built-in player is based on **Media3 / ExoPlayer** and supports:

- quality, voice-over, and balancer selection (Kodik, Aksor, Alloha, CVH, VK, Rutube, Sibnet,
  Zedfilm, Aniboom, Anistar, Amedia, AniLibria, AniDub, AiLiberty, Studio MIR, Sameband, AnimeVost, Animebesst, Ashdi,
  Fenix, Dream Cast, Collaps, Movy, AnimeON, Mikai, 4K);
- playback speed, scale and zoom, and automatic opening/ending skip;
- video quality enhancement with shaders (Anime4K);
- external subtitles via OpenSubtitles;
- "Filler/Recap" episode marks from Tenrai;
- previous/next episode navigation and auto-play of the next episode;
- mobile gestures (brightness, volume, seeking, zoom) and mouse control on TV;
- Picture-in-Picture, local file playback, and a rating suggestion after watching.

### Settings and integrations

- 🎨 App themes and background mode (light / dark / system).
- 🧩 Card sizes, poster quality, and content language.
- 🏡 TV Home (Preview Channel, Watch Next), FAQ, and GitHub Releases updates.

---

## Download & install

The latest version (`.apk` for Android / Android TV and `.ipa` for iOS) is available on **GitHub Releases**:

<p align="center">
  <a href="https://github.com/Helandy/YummyTV/releases/latest">
    <img alt="Download latest APK" src="https://img.shields.io/badge/Download%20latest%20APK-2ea44f?style=for-the-badge&logo=android&logoColor=white" />
  </a>
  <a href="https://github.com/Helandy/YummyTV/releases/latest">
    <img alt="Download latest IPA" src="https://img.shields.io/badge/Download%20latest%20IPA-000000?style=for-the-badge&logo=apple&logoColor=white" />
  </a>
</p>

- 🤖 **Android & Android TV**: [installation guide](docs/android-install.md) (APK, transferring to TV via LocalSend).
- 🍎 **iOS (iPhone & iPad, iOS 16.0+)**: [installation guide](docs/ios-install.md) (SideStore, Sideloadly, AltStore, TrollStore, first launch).

## For developers

Architecture, module structure, build instructions (including iOS), and technical notes live in [`docs/`](docs/README.md):

- [docs/README.md](docs/README.md) — documentation index;
- [docs/architecture.md](docs/architecture.md) and [docs/kmp-structure.md](docs/kmp-structure.md) — architecture and module structure;
- [docs/ios-build.md](docs/ios-build.md) and [docs/release-and-ci.md](docs/release-and-ci.md) — builds and releases.

### YummyAnime API token (`X-Application`) when building from source

The public repository does not include a built-in API token. To build from source, create an
application at [yummyid.me/apps](https://yummyid.me/apps) and add its
public token to `local.properties` in the project root:

```properties
yummytv.yaniApplicationToken=YOUR_PUBLIC_TOKEN
```

Without this property, the project builds with an empty default token — you can also enter your
token manually or create it automatically after sign-in under **Settings → API**.

## Limitations

YummyTV depends on YummyAnime and third-party video balancers. If the website, API, player, or
source is temporarily unavailable, some features or video playback may not work.

For users outside CIS countries, some video balancers may be unavailable due to regional
restrictions or IP blocks.

---

## ☕ Support the project

YummyTV is developed and maintained independently.

If you enjoy using the app and want to support its future development:

[![Support on Boosty](https://img.shields.io/badge/Support%20on-Boosty-orange?style=for-the-badge)](https://boosty.to/etozhesandy)

You can also support the project for free:

* ⭐ **Star the repository** — it helps others discover the project
* 🐞 **Report bugs** via [Issues](https://github.com/Helandy/YummyTV/issues)
* 💡 **Suggest improvements** via [Issues](https://github.com/Helandy/YummyTV/issues)

---

## Disclaimer

- YummyTV is an unofficial YummyAnime client.
- The app does not host, store, or distribute content.
- All rights belong to their respective owners.

## Attribution

Licensed under CC BY-NC 4.0 (see [LICENSE](LICENSE), [NOTICE](NOTICE)).
Any fork or derivative work, including work produced with AI agents, must keep NOTICE and
credit: "Based on YummyTV — <https://github.com/Helandy/YummyTV>".
