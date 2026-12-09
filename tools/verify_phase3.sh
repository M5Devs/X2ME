#!/usr/bin/env bash
# End-to-end Phase 3 verification: LCDUI widgets + softkey command bar,
# MMAPI audio backends (tone/PCM/MIDI), Nokia 2D APIs, and headless rendering.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD="$ROOT/build"
JAR="$BUILD/test/phase3.jar"
JAD="$BUILD/test/phase3.jad"

"$ROOT/tools/build_jars.sh"
cmake -S "$ROOT" -B "$BUILD" > /dev/null
cmake --build "$BUILD" -j "${JOBS:-4}"
"$ROOT/tools/build_phase3_midlet.sh"

cd "$ROOT"
export SDL_VIDEODRIVER="${SDL_VIDEODRIVER:-dummy}"
export SDL_AUDIODRIVER="${SDL_AUDIODRIVER:-dummy}"

run() {
        local name="$1"; shift
        ./build/x2me "$JAR" --jad "$JAD" "$@" > "$BUILD/phase3-$name.log" 2>&1
}

run audio --midlet test.AudioMidlet --frames 8 \
        --screenshot "$BUILD/phase3-audio.bmp"

run list --midlet test.ListMidlet --frames 20 \
        --inject "3:d:-2,5:d:-2,7:d:-5,9:d:-6,11:d:-2,13:d:-5" \
        --screenshot "$BUILD/phase3-list.bmp"

run list-menu --midlet test.ListMidlet --frames 12 \
        --inject "3:d:-2,5:d:-2,9:d:-6,11:d:-2" \
        --screenshot "$BUILD/phase3-list-menu.bmp"

run form --midlet test.FormMidlet --frames 30 \
        --inject "3:d:-2,5:d:-2,7:d:-4,9:d:-2,11:d:-5,13:d:-2,15:d:-5,17:d:65,19:d:66,21:d:-7" \
        --screenshot "$BUILD/phase3-form.bmp"

run alert --midlet test.AlertMidlet --frames 4 \
        --screenshot "$BUILD/phase3-alert.bmp"

run alert-return --midlet test.AlertMidlet --frames 30 \
        --screenshot "$BUILD/phase3-alert-return.bmp"

run canvas --midlet test.CanvasMidlet --frames 30 \
        --inject "3:d:-5,4:u:-5,5:d:-6,6:d:-7,7:d:-1,8:d:-2,9:d:-3,10:d:-4" \
        --screenshot "$BUILD/phase3-canvas.bmp"

run text --midlet test.TextBoxMidlet --frames 25 \
        --inject "3:d:65,5:d:66,7:d:-5,9:d:67,11:d:-8,13:d:-7" \
        --screenshot "$BUILD/phase3-text.bmp"

# Deterministic loopback HTTP check through the miniJVM GCF Connector.
mkdir -p "$BUILD/test/http"
printf 'hello-x2me\n' > "$BUILD/test/http/hello"
PORT=$(python3 -c 'import socket; s=socket.socket(); s.bind(("127.0.0.1", 0)); print(s.getsockname()[1]); s.close()')
python3 -m http.server "$PORT" --bind 127.0.0.1 --directory "$BUILD/test/http" \
        > "$BUILD/test/http-server.log" 2>&1 &
HTTP_PID=$!
trap 'kill "$HTTP_PID" 2>/dev/null || true' EXIT
for _ in $(seq 1 30); do
        if python3 -c "import socket,sys; s=socket.create_connection(('127.0.0.1', $PORT), 0.2); s.close()" 2>/dev/null; then
                break
        fi
        sleep 0.1
done
python3 - "$ROOT" "$PORT" "$BUILD" <<'PY'
import sys
root, port, build = sys.argv[1:]
source = open(root + "/tests/midlets/phase3/phase3.jad").read()
source = source.replace("MIDlet-Jar-URL: phase3.jar",
                        "MIDlet-Jar-URL: phase3.jar\nX2ME-Test-URL: http://127.0.0.1:" + port + "/hello")
open(build + "/test/phase3-net.jad", "w").write(source)
PY
./build/x2me "$JAR" --jad "$BUILD/test/phase3-net.jad" --midlet 7 --frames 4 \
        > "$BUILD/phase3-net.log" 2>&1
kill "$HTTP_PID" 2>/dev/null || true
wait "$HTTP_PID" 2>/dev/null || true
trap - EXIT

python3 "$ROOT/tools/verify_phase3.py" "$ROOT"
