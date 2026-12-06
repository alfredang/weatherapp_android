# Tertiary Weather (Android)

<p><a href="https://play.google.com/store/apps/details?id=com.tertiaryinfotech.tertiaryweatherapp"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80"></a></p>

A native **Android** weather app built with **Jetpack Compose** and **Material 3** — the
Android twin of the iOS [Tertiary Weather](https://apps.apple.com/us/app/tertiary-weather/id6785375222)
app. Search any city (or use your current location), pull live conditions from the free
**[Open-Meteo](https://open-meteo.com)** API, and find eateries, attractions and train stations
near you or in any city you travel to on a Google Map — behind a clean Material bottom navigation.

[![Get it on Google Play](https://img.shields.io/badge/Get%20it%20on-Google%20Play-414141?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.tertiaryweatherapp)

**[Get it on Google Play →](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.tertiaryweatherapp)** (`com.tertiaryinfotech.tertiaryweatherapp`)

## Features

- 📍 **Auto-detect current location** — on launch the app takes a fresh high-accuracy fix
  (every enabled provider at high accuracy until within 50 m or 10 s; last-known fixes only when
  under 2 minutes old) plus reverse geocoding, and shows the local weather and time; a location
  button re-detects on demand.
- 🔎 **Search any city or place** — free-text geocoding via Open-Meteo.
- 🌡️ **Live current weather** — temperature, feels-like, humidity, wind, and a WMO condition
  label with a matching Material icon (day/night aware).
- 🕐 **Live local time** — a running clock for the loaded place, in its own time zone.
- 🌍 **World Time** — a world-clock tab with live times for your chosen cities
  (add/remove, UTC-offset vs your device), each with its **current temperature and condition**
  (sunny, cloudy, rainy…), persisted across launches. Add
  **any city in the world**: pick from a popular list or search by name (e.g. Chongqing, Ipoh)
  and the city's time zone is looked up via Open-Meteo geocoding.
- 📍 **Nearby (for locals and travellers)** — a Google Map at street level on your location, or
  on any **city, area or address you search** (e.g. *Shibuya, Tokyo*, via the platform
  `Geocoder`), filtered to **eateries**, **tourist attractions** or **train stations**. Switch to
  **Earth view** (satellite + road names) and open **Street View** in Google Maps for a place or
  the map centre. Tap a place for walking directions or Street View.
- 🧭 **Material bottom navigation** — Weather, World Time, Nearby, Feedback (→ WhatsApp), and About.
- 🌦️ **Weather-concept theme** — a dynamic sky-gradient background that matches the current
  condition (clear/cloudy/rain/snow/storm), using the day palette in Light and the night
  palette in Dark.
- 🏙️ **Hero banner** — a colourful city-view illustration (sun, clouds, skyline) heads the
  Weather tab (`res/drawable-nodpi/hero_city.png`, source art in the iOS repo's `art/`).
- 🌓 **Light / Dark / System theme** — chosen in About, Light by default (SharedPreferences
  `settings/appearance`); every screen follows it — light blue (`#E2EFFF`) pages with white
  cards in Light, dark blue (`#0B1733`) pages with navy cards in Dark (`Theme.kt` colour
  schemes) — and the status-bar icons follow the choice.

## Tech Stack

| Layer | Choice |
|-------|--------|
| UI | Jetpack Compose (Material 3), min SDK 26 / target SDK 36 |
| Map | [maps-compose](https://github.com/googlemaps/android-maps-compose) (Google Maps SDK) on the Nearby tab; Street View opens in Google Maps |
| Location | `LocationManagerCompat` + platform `Geocoder` |
| Networking | `HttpURLConnection` + `org.json` (no extra deps) |
| Data source | [Open-Meteo](https://open-meteo.com) geocoding + forecast APIs (no key required) |

## Getting Started

```bash
# Debug build
./gradlew :app:assembleDebug

# The Nearby tab needs a Google Maps SDK key in local.properties (not committed):
#   MAPS_API_KEY=...
# Release AAB (needs keystore.properties + the upload keystore, not committed)
./gradlew :app:bundleRelease

# Publish to Google Play (shared service account, corporate developer account)
python3 scripts/play_release.py --track production --dry-run   # validate only
python3 scripts/play_release.py --track production             # upload AAB + screenshots, notes from CHANGELOG.md
python3 scripts/play_release.py --status
```

Open in Android Studio and run on any device/emulator with API 26+.

## Data Source

Weather and geocoding data © [Open-Meteo.com](https://open-meteo.com), licensed under CC BY 4.0.
Nearby map and places © Google.

## Acknowledgements

Developed by [Tertiary Infotech Academy Pte Ltd](https://www.tertiaryinfotech.com).
