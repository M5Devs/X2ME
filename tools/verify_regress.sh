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

# --- key mapping: the codes the web keypad sends must reach the game -------
KEY_LOG="$BUILD/keymap.log"
timeout 120 ./build/x2me "$BUILD/test/keymap.jar" --frames 200 \
        --inject "10:d:-1,12:u:-1,20:d:-2,22:u:-2,30:d:-3,32:u:-3,40:d:-4,42:u:-4,\
50:d:-5,52:u:-5,60:d:-6,62:u:-6,70:d:-7,72:u:-7,80:d:50,82:u:50,90:d:52,92:u:52,\
100:d:53,102:u:53,110:d:54,112:u:54,120:d:56,122:u:56,130:d:55,132:u:55,\
140:d:42,142:u:42,150:d:35,152:u:35" > "$KEY_LOG" 2>&1 || true

if grep -q "pass=false" "$KEY_LOG"; then
        echo "FAIL: getGameAction() mapping is wrong (see $KEY_LOG)" >&2
        grep "pass=false" "$KEY_LOG" >&2
        exit 1
fi
for want in \
        "key=-1 action=1" "key=-2 action=2" "key=-3 action=3" "key=-4 action=4" "key=-5 action=5" \
        "key=50 action=1" "key=56 action=2" "key=52 action=3" "key=54 action=4" "key=53 action=5" \
        "key=42 action=8" "key=35 action=9"; do
        grep -q "\[TEST\] $want " "$KEY_LOG" || {
                echo "FAIL: key mapping missing '$want' (see $KEY_LOG)" >&2
                exit 1
        }
done
grep -q "\[TEST\] release=-1" "$KEY_LOG" || {
        echo "FAIL: key release events are not delivered" >&2
        exit 1
}
echo "[verify] key mapping: -1..-7, digits, star, pound map to the J2ME actions"
