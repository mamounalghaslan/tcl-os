#!/bin/bash
# Tests the logic that needs no TV: shapes, dots, stars, moving around, and what happens around standby.
set -euo pipefail; cd "$(dirname "$0")/.."
[ -z "${JAVA_HOME:-}" ] || export PATH="$JAVA_HOME/bin:$PATH"
mkdir -p build/test
javac -d build/test src/tv/mg/home/{Glyphs,Field,Dots,Stars,Nav,WakeGate}.java test/LogicTest.java
java -cp build/test tv.mg.home.LogicTest test/logo.svg
