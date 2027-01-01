#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
export PATH="${HOME}/.local/share/mise/installs/java/temurin-17/bin:${PATH}"
javac -d "$classes" src/dev/satin/scrollhelper/TopScroll.java tests/TopScrollTest.java
java -ea -cp "$classes" dev.satin.scrollhelper.TopScrollTest
