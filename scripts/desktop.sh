#!/usr/bin/env bash
# Compare against the last reviewed desktop commit, even if several commits
# landed while mini wasn't open. Never execute code from the other checkout.
set -euo pipefail
cd "$(dirname "$0")/.."
desktop=${ASCIISPACE_DIR:-../asciispace}
mode=${1:---check}
if [[ ! -e "$desktop/.git" && "$mode" == --if-present ]]; then exit 0; fi
repo() { git -C "$desktop" "$@"; }
files=(art.mjs ascii.mjs glyphs.mjs silhouettes.mjs engine/assets.mjs
       engine/{collection,jupiter,motion,orbits,orbits-data,picture,render,scenery,seasons,space}.h
       plugin/astronomy-license.txt)
pin=generator/desktop.rev
case "$mode" in
    --import)
        rev=$(repo rev-parse --verify "${2:-HEAD}^{commit}")
        # Refuse to overwrite local changes to the shared sources.
        if [[ -n $(git status --porcelain -- generator) ]]; then
            echo "commit generator edits first" >&2
            exit 1
        fi
        mkdir -p build
        stage=$(mktemp -d build/desktop.XXXXXXXX)
        mkdir -p "$stage"/{engine,plugin}
        for path in "${files[@]}"; do
            repo show "$rev:$path" > "$stage/$path"
        done
        cp -R "$stage/." generator/
        echo "$rev" > "$pin"
        echo "review plugin changes, adjust android controls and run both checks before committing"
        ;;
    --check|--if-present)
        rev=$(cat "$pin")
        if ! repo cat-file -e "$rev^{commit}" 2>/dev/null; then
            echo "asciispace mini: desktop revision $rev unavailable, check the checkout and history" >&2
            exit 1
        fi
        changes=$(repo diff --name-only "$rev" HEAD -- engine plugin '*.mjs' ':!*.test.mjs')
        if [[ -n "$changes" ]]; then
            echo "asciispace mini: есть изменения после ${rev:0:8}. проверь перенос в android." >&2
            echo "$changes" >&2
            [[ "$mode" != --check ]] || exit 1
        fi
        for path in "${files[@]}"; do
            repo show "$rev:$path" | cmp - "generator/$path"
        done
        ;;
    *) echo "usage: bash scripts/desktop.sh [--check | --import [revision]]" >&2; exit 2 ;;
esac
