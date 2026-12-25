# asciispace mini

- keep the app offline and compatible with android 9 and up. use the system file picker without requesting access to the whole gallery. keep node.js at build time with no npm dependencies.
- run `nix develop --command bash scripts/check.sh` and `nix develop --command bash scripts/build.sh` before committing. check app changes on a test device or emulator. for rendering changes, inspect all six shapes as thumbnails and check the glyphs at 100%.
- keep builds, the sdk, signing keys and passwords in build/. keep wallpapers and screenshots in out/. preserve signing keys during cleanup. never change the wallpaper on a personal device without permission.
- for desktop parity, run `bash scripts/desktop.sh` with the sibling asciispace checkout and report pending changes. keep the shared sources identical to generator/desktop.rev. review the android controls, backwards compatibility and all 28 scene thumbnails when importing a new revision. see docs/development.md.
