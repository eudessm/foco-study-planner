#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build/app-classes
find src/main/java -name '*.java' -print > build/main-sources.txt
javac --release 21 -encoding UTF-8 -d build/app-classes @build/main-sources.txt
exec java -cp build/app-classes com.foco.planner.app.Main "$@"
