#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

BUILD="build/manual-test"
MAIN_CLASSES="$BUILD/classes"
TEST_CLASSES="$BUILD/test-classes"
mkdir -p "$MAIN_CLASSES" "$TEST_CLASSES"

find src/main/java -name '*.java' -print > "$BUILD/main-sources.txt"
printf '\n[1/3] Compiling application with Java 21...\n'
javac --release 21 -encoding UTF-8 -Xlint:all -d "$MAIN_CLASSES" @"$BUILD/main-sources.txt"

printf '\n[2/3] Compiling dependency-free verification runner...\n'
javac --release 21 -encoding UTF-8 -Xlint:all -cp "$MAIN_CLASSES" -d "$TEST_CLASSES" \
  src/test-support/java/com/foco/planner/SmokeTest.java

printf '\n[3/3] Running checks...\n'
java -ea -cp "$MAIN_CLASSES:$TEST_CLASSES" com.foco.planner.SmokeTest
