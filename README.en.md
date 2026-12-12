<p align="center"><img src="twa.png" alt="icon" width="420"></p>

<h1 align="center"> Turbowarp Android</h1>

<p align="center">
  <a href="README.md">繁體中文</a> ·
  <a href="README.zh.md">简体中文</a> ·
  <b>English</b>
</p>

> The full TurboWarp editor in your pocket — projects open even offline.

---

## What it is

Turbowarp Android bundles the [TurboWarp](https://turbowarp.org) editor **entirely inside the app**, so it opens right away without loading anything from the network.

Projects are stored locally and can be exported as `.sb3` at any time. The UI is built on Material Design 3, with dark mode, 8 theme colours, 4 fonts and a Chinese/English interface.

## Features

| Feature | Description |
| --- | --- |
| Offline editor | Editor, block icons and the add-ons page are all bundled |
| Project list | Card grid with thumbnails and last-modified times |
| Save / export | One tap to save locally, or export `.sb3` to Download |
| Share | Send `.sb3` straight to WeChat, QQ, etc. |
| Import | Local `.sb3`, or a Scratch project link / ID |
| Theme | 8 presets + custom colour; dark mode follows into the editor |
| Font | System default / Source Han Sans / Source Han Serif / Rounded |
| Bilingual | 简体中文 / English for both the app and the editor |

## Home screen

**Import** and **Settings** sit at the top right; the middle is the project grid, where each card's `⋮` menu offers export, rename, share and delete; the `+` button creates a new project.

## Editor

- No extra red title bar — the whole screen belongs to the editor
- Top right: the app's **Back / Settings / Save** buttons; Settings includes page zoom (60%–160%). Unused menu items (Save to file, Save as, Package) are removed
- The project name field in the menu bar renames the project and syncs back home
- The add-ons page is bundled; Back returns to the editor
- Theme colour, font and dark mode apply inside the editor too

## Settings

| Setting | Values |
| --- | --- |
| Theme colour | 8 presets, or any custom colour |
| Dark mode | System / light / dark |
| Font | System default / Source Han Sans / Source Han Serif / Rounded |
| High contrast | On / off |
| Language | System / Chinese / English |

## Import & export

- **From this device**: pick a `.sb3`; it opens automatically and takes its name from the file
- **From Scratch**: enter a link or ID (e.g. `104`), fetched via TurboWarp's proxy; costumes and sounds still load from the Scratch CDN, so the first open needs a network
- **Save**: the editor's Save button writes to app-private storage
- **Export / share**: export from the card menu to Download, or share straight to WeChat / QQ

## Install

Download `turbowarp_android.apk` from the [releases page](https://github.com/Toushou-114514/Turbowarp_Android/releases/latest) and install. The APK is about 14 MB; installing over an older version keeps your projects.

## FAQ

**Blank screen?** The first launch unpacks bundled resources; if it stays blank, update Android System WebView.

**Sprites blank after importing from Scratch?** Costumes and sounds are fetched from the CDN; they come back once you are online.

**Export fails?** Android 9 and below need storage permission.

## Known limits

- Asset libraries, extensions and Scratch-imported assets need a network
- No cloud sync, sign-in or online publishing
- Projects live in app-private storage and are removed on uninstall — export backups

## Developers

No Gradle: aapt2 → javac → d8 → zipalign → apksigner. The UI depends on AndroidX AppCompat + Material Components 1.12 (dependencies vendored in `.deps/`).

```sh
ANDROID_JAR=/path/to/android.jar D8JAR=/path/to/r8.jar bash build-native.sh
```

Output is `build/turbowarp_android.apk`. Sources in `src/app/turbowarp/android/`, editor in `assets/www/`, fonts in `assets/fonts/`.

## Credits & licence

- Editor: [TurboWarp](https://turbowarp.org), GPL-3.0
- Runtime: [Scratch](https://scratch.mit.edu), scratch-gui, scratch-vm
- Unofficial project, not affiliated with the Scratch Foundation or the TurboWarp team

## Elsewhere

- Toushou — https://github.com/Toushou-114514
- Repository: https://github.com/Toushou-114514/Turbowarp_Android
