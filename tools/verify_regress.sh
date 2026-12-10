#!/usr/bin/env bash
# Regression check: repaint()/serviceRepaints() called from inside paint()
# must not recurse, and Graphics state must be reset for every frame.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD="$ROOT/build"
LOG="$BUILD/regress.log"
BMP="$BUILD/regress.bmp"

"$ROOT/tools/build_jars.sh"
cmake -S "$ROOT" -B "$BUILD" > /dev/null
cmake --build "$BUILD" -j "${JOBS:-4}"
"$ROOT/tools/build_regress_midlet.sh"

cd "$ROOT"
export SDL_VIDEODRIVER="${SDL_VIDEODRIVER:-dummy}"
export SDL_AUDIODRIVER="${SDL_AUDIODRIVER:-dummy}"
timeout 120 ./build/x2me "$BUILD/test/regress.jar" --jad "$BUILD/test/regress.jad" \
        --frames 400 --screenshot "$BMP" > "$LOG" 2>&1

grep -q "\[TEST\] repaint-frames=30 clip-clean=true" "$LOG" || {
        echo "FAIL: re-entrant repaint regression (see $LOG)" >&2
        tail -40 "$LOG" >&2
        exit 1
}
if grep -q "StackOverflowError" "$LOG"; then
        echo "FAIL: StackOverflowError still occurs" >&2
        exit 1
fi
grep -q "\[X2ME\] exit 0" "$LOG" || { echo "FAIL: emulator exited with an error" >&2; exit 1; }
python3 - "$BMP" <<'PY'
import sys
from tools.verify_phase2 import Bmp

bmp = Bmp(sys.argv[1])
assert bmp.count((0, 0, 128), 0, 0, 240, 320) > 20000, "background not painted"
print("[verify] re-entrant repaint: no recursion, graphics state reset")
PY

# --- runaway recursion: catchable StackOverflowError, no abort, screen hint ---
SO_LOG="$BUILD/stackoverflow.log"
timeout 120 ./build/x2me "$BUILD/test/stackoverflow.jar" --frames 400 \
        --screenshot "$BUILD/stackoverflow.bmp" > "$SO_LOG" 2>&1 || true

grep -q "\[X2ME\] screen 320x240 from X2ME-Screen-Size" "$SO_LOG" || {
        echo "FAIL: screen-size hint from the manifest was not applied" >&2
        tail -20 "$SO_LOG" >&2
        exit 1
}
grep -q "\[TEST\] caught java.lang.StackOverflowError" "$SO_LOG" || {
        echo "FAIL: StackOverflowError was not raised as a catchable Java exception" >&2
        tail -40 "$SO_LOG" >&2
        exit 1
}
grep -q "java.lang.StackOverflowError" "$SO_LOG" || {
        echo "FAIL: no Java stack trace logged for the overflow" >&2
        exit 1
}
grep -q "\[TEST\] overflow-survived" "$SO_LOG" || {
        echo "FAIL: the MIDlet did not keep running after the overflow" >&2
        exit 1
}
grep -q "\[X2ME\] exit 0" "$SO_LOG" || {
        echo "FAIL: emulator aborted on StackOverflowError" >&2
        tail -20 "$SO_LOG" >&2
        exit 1
}
echo "[verify] stack overflow: catchable, traced, emulator survives"
