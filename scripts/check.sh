#!/usr/bin/env bash
source "$(dirname "$0")/env.sh"
mkdir -p out build/test
node --test
node generator/build.mjs build/grids
javac --release 8 -Xlint:-options -d build/test src/{Photo,Scene,Renderer}.java test/Check.java
java -Djava.awt.headless=true -cp build/test dev.dr6m6.asciispacemini.Check
