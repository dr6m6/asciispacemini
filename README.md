# asciispace mini

live ascii wallpapers for android. pick one of 28 animated scenes or turn a photo into ascii art. adjust the glow, switch palettes and tap the preview to see your wallpaper full screen.

![a white ascii moth folding its wings against a black background](docs/demos/mono.gif)

[install](#installation) · [gallery](#gallery) · [studio](#studio) · [development](docs/development.md) · [desktop version](https://github.com/dr6m6/asciispace) · [license](#license)

## gallery

| rift | moon | quill |
|:---:|:---:|:---:|
| ![a crimson rift opening along a moving seam](docs/demos/rift.gif) | ![a blue crescent rocking with a star](docs/demos/moon.gif) | ![a silver feather bending from tip to stem](docs/demos/quill.gif) |
| **star** | **thorn** | **moth** |
| ![an amber star spinning around its center](docs/demos/star.gif) | ![green thorns unfolding one by one](docs/demos/thorn.gif) | ![a lilac moth flapping its wings](docs/demos/moth.gif) |

the studio starts in black and white. try **wine**, **frost**, **silver**, **amber**, **jade** and **dusk** under **palettes** to match the gallery.

## installation

requires android 9 or later and a launcher that supports live wallpapers. tested on android 13. the app runs offline. the latest release can lag behind this checkout. see [development](docs/development.md) to build the current version.

1. for a published build, download [asciispacemini.apk](https://github.com/dr6m6/asciispacemini/releases/latest/download/asciispacemini.apk) and open it on your phone.
2. open **asciispace mini**, choose a scene and tap **set wallpaper**.
3. confirm in the android preview. your phone decides which screens you can use.

while asciispace mini is active, you can edit a draft without changing your wallpaper. tap **update wallpaper** to apply it. to switch back, choose another wallpaper in android settings.

## studio

### choose a scene

below the preview, choose **shapes**, **live scenes**, **space** or **nature**. tap a scene name to see it above. **fit** shows the entire scene and **100%** shows the center at native render resolution. tap the preview to see the full phone layout.

scroll down to adjust scale and detail under **image**. for space scenes, open **scene** to adjust the model and stars.

- **live scenes** includes luna, saturn, jelly, bloom, tide, abyss, eclipse and galaxy.
- **nature** includes aurora, sakura, manta, eye and peaks.
- **space** includes jupiter, whirlpool, nursery, comet, binary, helix, sombrero, pulsar and sun. each model after jupiter has three sliders and remembers its own palette. **image → original colors** restores the scene’s colors and keeps the model settings.

open the **jupiter** template for warm colors. selecting jupiter directly keeps your current palette. its four moons and their shadows follow an approximate offline model. **motion → orbit speed** goes up to 3600×. return to 1× to follow the system clock. the star count, drift, twinkle and colors are separate from the planet. **fx speed** changes shimmer and star movement.

### slow down the wings

pick **moth** in **shapes**. set **scale** to 94% and **glow level** to 135% under **image**. select **palettes → mono** for the opening animation. under **motion**, turn on **flap wings**, set **speed** to 70% and choose a **frame limit** of 24 fps. drag speed down to 1% to see the wings almost stop.

**shimmer** varies the light and letters. **seasons** offers snow, petals, seeds and leaves. each remembers its color. amount and fall speed are shared. to freeze a scene, turn off its motion switches and set amount to zero. jupiter always follows its orbit.

**lock lift** raises a figure on the lock screen if your launcher shows the live wallpaper there. leave room above the figure by lowering its scale. photos and seasonal effects stay in place.

### use a photo

tap **choose photo** below the preview. the system picker lets you share a single file with the app. asciispace mini stores a brightness map locally. the original stays in place.

photos start at 100%. under **framing**, **fit** keeps the whole picture, **crop** fills the screen and **stretch** changes the proportions to fill it. choosing a mode resets scale to 100%. adjust **horizontal** and **vertical** to change the framing, or tap **center image**. after trying another scene, tap **photo** to return. **image → invert image** reverses the brightness while keeping the palette.

scale runs from 25% to 200%. all scenes and photos use the same four detail levels.

| cell size | detail |
|:---:|:---|
| 12 × 18 | coarse |
| 6 × 9 | classic |
| 4 × 6 | fine, the default |
| 3 × 4 | ultra |

### keep a favorite

choose a preset under **palettes**. to edit individual colors, open **image** and tap **text**, **glow** or **background**. enter a hex value or adjust the rgb sliders. **palettes → my palettes** also saves moon, star and accent colors. tap a star to apply a favorite and move it to the front. **restore defaults** brings back deleted built-in palettes.

open **templates** and tap **save scene** to keep the whole setup, including the brightness map for an imported photo.

## development

see [build instructions, tests and renderer internals](docs/development.md). the [original asciispace](https://github.com/dr6m6/asciispace) runs on noctalia and wayland.

## license

asciispace mini is licensed under [gpl-3.0](LICENSE), version 3 only. the [tabler sparkles icon](https://tabler.io/icons/icon/sparkles) keeps its [mit license](NOTICE). the orbital series and calculations from astronomy engine retain their [mit license](generator/plugin/astronomy-license.txt).
