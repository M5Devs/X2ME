#!/usr/bin/env bash
# End-to-end Phase 2 verification: builds the emulator and a real MIDlet jar,
# runs it headless twice, injects key events and checks the framebuffer.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD="$ROOT/build"
JAR="$BUILD/test/phase2.jar"
JAD="$BUILD/test/phase2.jad"
INJECT="2:d:-4,3:u:-4,3:d:-5,4:u:-5,4:r:-4,5:u:-4"

"$ROOT/tools/build_jars.sh"
cmake -S "$ROOT" -B "$BUILD" > /dev/null
cmake --build "$BUILD" -j "${JOBS:-4}"
"$ROOT/tools/build_test_midlet.sh"

rm -rf "$ROOT/rms/X2ME_Phase2_Test"

cd "$ROOT"
export SDL_VIDEODRIVER="${SDL_VIDEODRIVER:-dummy}"
./build/x2me "$JAR" --jad "$JAD" --frames 6 --inject "$INJECT" \
	--screenshot "$BUILD/phase2-run1.bmp" > "$BUILD/phase2-run1.log" 2>&1
./build/x2me "$JAR" --jad "$JAD" --frames 6 --inject "$INJECT" \
	--screenshot "$BUILD/phase2-run2.bmp" > "$BUILD/phase2-run2.log" 2>&1

python3 "$ROOT/tools/verify_phase2.py" \
	"$BUILD/phase2-run1.log" "$BUILD/phase2-run1.bmp" \
	"$BUILD/phase2-run2.log" "$BUILD/phase2-run2.bmp"
