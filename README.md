# Mini Notes

A deliberately small Android notes app: add a note, see your notes, delete a note.
Everything is stored locally on the device — no account, no network, no analytics.

## Features

- Modern, clean Material-style interface (custom dark theme, no libraries)
- Add a note (title + body)
- Browse all saved notes, newest first, with relative timestamps
- Delete a note with an undo snackbar
- Notes persist across restarts (stored in app-private `SharedPreferences`, one line of data per note)

## Screens

| Screen | What it does |
| --- | --- |
| Home | Header with note count, scrollable note list, empty state |
| Add note sheet | Bottom sheet with title and body fields, Save button |
| Empty state | Explains the app and offers the same add action |

## Tech

- Plain Java + XML views (no Gradle, no Jetpack, no third-party dependencies)
- `minSdk 26`, `targetSdk 35`, `compileSdk 35`
- Data layer: small `NoteStore` class that serializes notes as escaped `~`-separated records

## Project layout

```
AndroidManifest.xml
build.sh                 # on-device build: aapt2 + javac + d8 + apksigner
res/
  layout/activity_main.xml
  layout/item_note.xml
  layout/dialog_add_note.xml
  drawable/              # rounded card, header background, icons
  values/                # colors, strings, styles
src/com/konprostart/mininotes/
  MainActivity.java      # list, add sheet, delete + undo
  Note.java              # model
  NoteStore.java         # local persistence
  NotesAdapter.java      # RecyclerView adapter
.github/workflows/build-apk.yml
```

## Build

### Locally, on the device (no PC, no Gradle)

```sh
./build.sh
# APK: build/MiniNotes.apk
```

Requires `aapt2`, `javac` (JDK 17/21), `d8`, `apksigner` and an `android.jar`
(set `ANDROID_JAR` or place it at `$HOME/android-sdk/platforms/android-35/android.jar`).
Run `./build.sh` from any directory; the output goes to `build/MiniNotes.apk`.
The APK is signed with the standard Android **debug** keystore and is meant for
testing on your own device — not for distribution.

### On GitHub Actions

The workflow in `.github/workflows/build-apk.yml` runs on every push to `main`
and on manual `workflow_dispatch`. It installs JDK 17 and the Android SDK
build-tools/platform, runs aapt2 + javac + d8 + apksigner, and uploads the signed
APK as a workflow artifact for 30 days. It does **not** create releases.

## Install

```sh
adb install -r build/MiniNotes.apk
```

## License

MIT
