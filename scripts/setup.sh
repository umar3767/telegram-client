#!/usr/bin/env bash
set -euo pipefail
# Bootstrap only: no heavy builds or tests during environment initialization.
git --version
java -version
if [[ -f .gitmodules ]]; then git submodule sync --recursive; git submodule update --init --recursive; fi
if [[ -f gradlew ]]; then chmod +x gradlew; fi
printf '%s\n' 'Inspect upstream pinned SDK/NDK/JDK requirements; configure environment and cache accordingly. No build performed.'
