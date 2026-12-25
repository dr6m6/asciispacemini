# development

## build

run from the repository root on x86-64 linux. the [nix shell](../flake.nix) supplies jdk 21, node.js 22, python 3, a host c compiler, curl, unzip and adb. on nixos the android build tools use nix-ld. no npm packages are needed.

```sh
git clone https://github.com/dr6m6/asciispacemini.git
cd asciispacemini
nix develop --command bash scripts/check.sh
nix develop --command bash scripts/build.sh
```

the [setup script](../scripts/setup.sh) downloads android platform 33 ext5, build tools 35 and ndk r29 from google, verifies the archives against pinned sha256 hashes and extracts them to `build/sdk`. to use an existing sdk, set `ANDROID_JAR` to the platform jar and `ANDROID_BUILD_TOOLS` to the build tools directory. set `ANDROID_NDK_HOME` to reuse an existing ndk.

the [build script](../scripts/build.sh) compiles the renderer with [ndk clang](https://developer.android.com/ndk/guides/other_build_systems) for arm64-v8a, armeabi-v7a, x86_64 and x86 at api 28, packages the native libraries and resources, compiles the java sources with javac and d8, aligns the apk and verifies its signature. the result is `build/asciispacemini.apk`.

the first build generates a local signing key. back up `build/asciispacemini.p12` and `build/asciispacemini.pass` privately before cleaning the build directory. updates require the same signing key. use a separate test device for local builds if you have the published version installed.

## keeping up with asciispace

the [pinned commit](../generator/desktop.rev) identifies the desktop sources in [generator](../generator). builds work without a desktop checkout. the android app compiles the same c renderer as [asciispace](https://github.com/dr6m6/asciispace), avoiding a second implementation of each animation. the ndk adds a large one-time download. node runs only at build time.

with sibling checkouts, `bash scripts/desktop.sh` lists changes in the desktop engine, generators and plugin since the pin. a difference returns a nonzero status. `scripts/check.sh` also warns about pending changes and checks the imported files against the pin. use `ASCIISPACE_DIR` for another checkout.

to see a reminder immediately after desktop commits, install the [local post-commit hook](https://git-scm.com/docs/githooks#_post_commit) once per desktop clone. the example assumes sibling directories, standard git hooks and an unused hook path. if you already have a hook, integrate the check into it. it only prints a reminder and never blocks commits.

```sh
test ! -e ../asciispace/.git/hooks/post-commit && install -m 755 scripts/post-commit ../asciispace/.git/hooks/post-commit
```

to port an update, review the desktop changes first. `bash scripts/desktop.sh --import` copies the listed files from the desktop commit and updates the pin locally. add new engine files to the list if needed. review android-specific changes to scene ids, controls, defaults and storage against `plugin/scenes.luau` and `plugin/panel.luau`. run both checks, test the apk, then commit the pin with the port. the hook does not copy files, install an apk or publish anything.

## checks

`node --test test/*.test.mjs` compares the generated font and all six grids with the desktop reference. [check.sh](../scripts/check.sh) also checks monochrome rendering, palette changes, motion, static frames, all four seasonal effects, star overlays, orbital rates, photo framing, inversion and scene storage. inspect the 28 1080 × 2400 frames in `out/` at thumbnail size and at 100%.

to install on a test device, set `ANDROID_SERIAL` to the serial shown by `adb devices`.

```sh
adb -s "$ANDROID_SERIAL" install -r build/asciispacemini.apk
adb -s "$ANDROID_SERIAL" shell am start -n dev.dr6m6.asciispacemini/.Studio
```

check **choose photo** and **my palettes** at narrow widths and with larger text. rotate the screen and open the full-screen preview. save a photo template, switch shapes and reopen the template after restarting the app. on an emulator, set the wallpaper and verify that drafts stay separate until you tap **update wallpaper**.

to regenerate the animated gallery, make ffmpeg available on your path and run `nix develop --command bash scripts/gallery.sh`. the [demo program](../scripts/Demo.java) renders one cycle of each shape with snow disabled. the gifs use cropped frames and shorter loops for the readme.

## renderer

[assets.mjs](../generator/engine/assets.mjs) generates a bitmap font, six 320 × 120 grids and surface maps for luna and jupiter. [native.sh](../scripts/native.sh) adapts the desktop picture loader for private android brightness maps and uses 64-bit time for accelerated orbits. [renderer.c](../src/renderer.c) accepts the desktop scene protocol over jni. native calls are serialized because the renderer shares scratch space. the studio and wallpaper engines keep separate frame and overlay caches. the frame buffer is limited to 2.8 million pixels and 3000 pixels on the longer side.

[wallpaperservice.engine](https://developer.android.com/reference/android/service/wallpaper/WallpaperService.Engine) reports when the wallpaper is hidden so the loop can stop. a still scene draws once. stars and seasonal particles reuse a cached background when the figure is still. the studio and wallpaper read shared monotonic timestamps. after reboot the app resets them and restarts accelerated orbits from current utc. [wallpapermanager](https://developer.android.com/reference/android/app/WallpaperManager#ACTION_CHANGE_LIVE_WALLPAPER) opens the system confirmation screen.

## photos and storage

[imagedecoder](https://developer.android.com/reference/android/graphics/ImageDecoder) reads the selected file at up to 1440 pixels on its longer side. only the brightness map goes into private app storage. the draft, applied scene and templates can reference the same map. on the first studio launch in a new process the app removes unreferenced maps.

the app needs no network or gallery permissions. uninstalling it removes its local templates and palettes.
