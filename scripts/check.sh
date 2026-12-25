#!/usr/bin/env bash
source "$(dirname "$0")/env.sh"
mkdir -p out build/test
bash scripts/desktop.sh --if-present
node --test test/*.test.mjs
bash scripts/native.sh build/test host
javac --release 8 -Xlint:-options -d build/test src/{Photo,Scene,Renderer}.java test/Check.java
java -Djava.library.path=build/test -Djava.awt.headless=true -cp build/test dev.dr6m6.asciispacemini.Check
