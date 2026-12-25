#!/usr/bin/env bash
source "$(dirname "$0")/env.sh"
mkdir -p docs/demos build/gallery
bash scripts/native.sh build/gallery host
javac --release 8 -Xlint:-options -d build/gallery src/{Photo,Scene,Renderer}.java scripts/Demo.java

demo() {
    local name=$1 shape=$2 palette=$3 frames=$4 fps=$5 width=$6 height=$7
    java -Djava.library.path=build/gallery -cp build/gallery dev.dr6m6.asciispacemini.Demo "$shape" "$palette" "$frames" |
        ffmpeg -y -v error -f rawvideo -video_size 1080x1080 -pixel_format rgb24 -framerate "$fps" -i - \
        -filter_complex "scale=$width:$width:flags=lanczos,crop=$width:$height,split[a][b];[a]palettegen=max_colors=64[p];[b][p]paletteuse=dither=none" \
        -loop 0 "docs/demos/$name.gif"
}

demo mono  1 2 38 16 600 410
demo rift  0 5 36 10 244 244
demo moon  4 1 60 10 244 244
demo quill 3 8 40 10 244 244
demo star  2 6 80  8 244 244
demo thorn 5 7 34 10 244 244
demo moth  1 0 28 12 244 244
