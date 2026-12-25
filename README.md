# asciispace mini

live ascii wallpapers for android. pick one of six animated shapes or turn a photo into ascii art. adjust the glow, switch palettes and tap the preview to see your wallpaper full screen.

![a white ascii moth folding its wings against a black background](docs/demos/mono.gif)

[install](#installation) · [gallery](#gallery) · [studio](#studio) · [development](docs/development.md) · [desktop version](https://github.com/dr6m6/asciispace) · [license](#license)

## gallery

| rift | moon | quill |
|:---:|:---:|:---:|
| ![a crimson rift opening along a moving seam](docs/demos/rift.gif) | ![a blue crescent rocking with a star](docs/demos/moon.gif) | ![a silver feather bending from tip to stem](docs/demos/quill.gif) |
| **star** | **thorn** | **moth** |
| ![an amber star spinning around its center](docs/demos/star.gif) | ![green thorns unfolding one by one](docs/demos/thorn.gif) | ![a lilac moth flapping its wings](docs/demos/moth.gif) |

the studio starts in black and white. try **wine**, **frost**, **silver**, **amber**, **jade** and **dusk** under **color** to match the gallery.

## installation

requires android 9 or later and a launcher that supports live wallpapers. tested on android 13. the app runs offline.

1. download [asciispacemini.apk](https://github.com/dr6m6/asciispacemini/releases/latest/download/asciispacemini.apk) and open it on your phone.
2. open **asciispace mini**, choose a scene and tap **set wallpaper**.
3. confirm in the android preview. your phone decides which screens you can use.

while asciispace mini is active, you can edit a draft without changing your wallpaper. tap **update wallpaper** to apply it. to switch back, choose another wallpaper in android settings.

## studio

### slow down the wings

pick **moth** in **scene**. set **scale** to 94% and **glow** to 135% under **color**. select **mono** for the opening animation. under **motion**, turn on **flap wings**, set **speed** to 70% and choose a **frame limit** of 24 fps. drag speed down to 1% to see the wings almost stop.

**breathe** changes the size slightly. **shimmer** varies the light and letters. **snow** has its own color, flake count and fall speed. to freeze the scene, turn off all motion switches and set flakes to zero.

### use a photo

tap **choose photo** in **scene**. the system picker lets you share a single file with the app. asciispace mini stores a brightness map locally. the original stays in place.

photos start at 100%, fitted to the preview. tap the preview to see the full phone layout. zoom up to 200% to crop around the center. **invert image** reverses the brightness while keeping the palette.

| cell size | detail |
|:---:|:---|
| 12 × 18 | coarse |
| 6 × 9 | classic |
| 4 × 6 | fine, the default |
| 3 × 4 | ultra |

### keep a favorite

under **color**, swipe through the palettes or tap **text**, **glow** and **bg** to enter a hex value or adjust the rgb sliders. **my palettes** saves the three colors together.

open **templates** and tap **save scene** to keep the whole setup, including the brightness map for an imported photo.

## development

see [build instructions, tests and renderer internals](docs/development.md). the [original asciispace](https://github.com/dr6m6/asciispace) runs on noctalia and wayland.

## license

asciispace mini is licensed under [gpl-3.0](LICENSE), version 3 only. the [tabler sparkles icon](https://tabler.io/icons/icon/sparkles) keeps its [mit license](NOTICE).
