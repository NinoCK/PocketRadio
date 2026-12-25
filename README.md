# PocketRadio

A simple radio for Android phones, made for someone who just wants to press a button and hear their station. Kotlin,
Jetpack Compose and Material 3 Expressive; part of the Pocket family of apps.

![PocketRadio in light and dark](docs/screenshot.png)

- **One screen.** Favourites as large tiles at the top, all other stations below, and the player always at the bottom.
- **Pins.** The pin next to a station moves it to the favourites. Every change offers Undo. Μουσικός 98.6 and Δίεση 101.3
  are pinned from the start.
- **A tuning dial**, like an old radio's: drag the needle to a station, or use the previous and next buttons.
- **Keeps playing** with the screen off or the app closed, with controls in the notification, on the lock screen and on
  headphones. If the internet drops, it reconnects by itself.
- Greek and English, light and dark, and layouts for large text, small phones and landscape.

## Stations

The stations are in `app/src/main/java/io/github/ninock/pocketradio/data/Stations.kt`, each with the public live stream
of the station itself. To add one, add a line there; the address must be an `https` MP3 or AAC stream. If a station
stops working, its address has probably changed.

The app contacts only the station being played. It has no accounts, ads or tracking.

## Build

    ./gradlew :app:assembleRelease

With a `keystore.properties` in the project folder the build is signed with that key, otherwise with this computer's
debug key. An app signed with one key can't be updated by a build signed with the other.
