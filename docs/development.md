# development

## build

run from the repository root on x86-64 linux. the [nix shell](../flake.nix) supplies jdk 21, node.js 22, python 3, curl, unzip and adb. on nixos the android build tools use nix-ld. no npm packages are needed.

```sh
git clone https://github.com/dr6m6/asciispacemini.git
cd asciispacemini
nix develop --command bash scripts/check.sh
nix develop --command bash scripts/build.sh
```

the [setup script](../scripts/setup.sh) downloads android platform 33 ext5 and build tools 35 from google, verifies both archives against pinned sha256 hashes and extracts them to `build/sdk`. to use an existing sdk, set `ANDROID_JAR` to the platform jar and `ANDROID_BUILD_TOOLS` to the build tools directory.

the [build script](../scripts/build.sh) packages the grids and resources, compiles the java sources with javac and d8, aligns the apk and verifies its signature. the result is `build/asciispacemini.apk`.

the first build generates a local signing key. back up `build/asciispacemini.p12` and `build/asciispacemini.pass` privately before cleaning the build directory. updates require the same signing key. use a separate test device for local builds if you have the published version installed.

## checks

`node --test` compares the generated font and all six grids with the desktop reference. [check.sh](../scripts/check.sh) also checks monochrome rendering, palette changes, motion, static frames, overlapping snowflakes, image sampling, inversion and scene storage. inspect the six 1080 × 2400 frames in `out/` at thumbnail size and at 100%.

to install on a test device, set `ANDROID_SERIAL` to the serial shown by `adb devices`.

```sh
adb -s "$ANDROID_SERIAL" install -r build/asciispacemini.apk
adb -s "$ANDROID_SERIAL" shell am start -n dev.dr6m6.asciispacemini/.Studio
```

check **choose photo** and **my palettes** at narrow widths and with larger text. rotate the screen and open the full-screen preview. save a photo template, switch shapes and reopen the template after restarting the app. on an emulator, set the wallpaper and verify that drafts stay separate until you tap **update wallpaper**.

to regenerate the animated gallery, make ffmpeg available on your path and run `nix develop --command bash scripts/gallery.sh`. the [demo program](../scripts/Demo.java) renders one cycle of each shape with snow disabled. the gifs use cropped frames and shorter loops for the readme.

## renderer

the [generator](../generator) uses the glyphs, paths and seeds from [asciispace](https://github.com/dr6m6/asciispace/tree/b81501babbb6de4b5495a92ae944ce5531cbbd84). each of the six 320 × 120 grids stores a glyph, intensity and two glow levels per cell.

the [renderer](../src/Renderer.java) maps each moving cell back to the resting pose, interpolates the light levels and uses the glyph from the strongest sample. [the studio](../src/Studio.java) and each [wallpaper engine](../src/SpaceWallpaper.java) share the grid data and run independent render loops. the frame buffer is limited to 2.8 million pixels and 3000 pixels on the longer side.

[wallpaperservice.engine](https://developer.android.com/reference/android/service/wallpaper/WallpaperService.Engine) reports when the wallpaper is hidden so the loop can stop. a still scene draws once. with only snow moving, the loop reuses a cached background. [wallpapermanager](https://developer.android.com/reference/android/app/WallpaperManager#ACTION_CHANGE_LIVE_WALLPAPER) opens the system confirmation screen.

## photos and storage

[imagedecoder](https://developer.android.com/reference/android/graphics/ImageDecoder) reads the selected file at up to 1440 pixels on its longer side. only the brightness map goes into private app storage. the draft, applied scene and templates can reference the same map. on the first studio launch in a new process the app removes unreferenced maps.

the app needs no network or gallery permissions. uninstalling it removes its local templates and palettes.
