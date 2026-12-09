#!/usr/bin/env bash
# End-to-end Phase 4 verification: M3G, Mascot Capsule, touch, JSR-75,
# and the portable GLES2 shader smoke test.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD="$ROOT/build"
JAR="$BUILD/test/phase4.jar"
JAD="$BUILD/test/phase4.jad"

"$ROOT/tools/build_jars.sh"
cmake -S "$ROOT" -B "$BUILD" > /dev/null
cmake --build "$BUILD" -j "${JOBS:-4}"
"$ROOT/tools/build_phase4_midlet.sh"

cd "$ROOT"
export SDL_AUDIODRIVER="${SDL_AUDIODRIVER:-dummy}"
export SDL_VIDEODRIVER="${SDL_VIDEODRIVER:-dummy}"
rm -rf data

run() {
        local name="$1"; shift
        ./build/x2me "$JAR" --jad "$JAD" "$@" > "$BUILD/phase4-$name.log" 2>&1
}

run m3g --midlet test.M3GMidlet --frames 16 --screenshot "$BUILD/phase4-m3g.bmp"
run mascot --midlet test.MascotMidlet --frames 12 --screenshot "$BUILD/phase4-mascot.bmp"
run touch --midlet test.TouchMidlet --frames 12         --pointer "2:d:40:60,4:m:80:120,6:u:80:120"         --screenshot "$BUILD/phase4-touch.bmp"
run file --midlet test.FileMidlet --frames 5

# The GLES2 smoke test needs a GL-capable SDL video driver (offscreen/EGL).
SDL_VIDEODRIVER=offscreen run gl --midlet test.GLMidlet --frames 3

python3 "$ROOT/tools/verify_phase4.py" "$BUILD"
