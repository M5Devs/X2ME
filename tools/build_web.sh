#!/usr/bin/env bash
# Builds X2ME for the browser with Emscripten.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BUILD="${1:-$ROOT/build-web}"
DIST="$ROOT/web/dist"

if ! command -v emcmake >/dev/null 2>&1 || ! command -v emcc >/dev/null 2>&1; then
        echo "error: Emscripten is not on PATH." >&2
        echo "Install emsdk and run: source /path/to/emsdk/emsdk_env.sh" >&2
        exit 2
fi

emcmake cmake -S "$ROOT" -B "$BUILD" \
        -G "${X2ME_WEB_GENERATOR:-Ninja}" \
        -DCMAKE_BUILD_TYPE=Release \
        -DX2ME_BUILD_JARS=ON \
        -DX2ME_FETCH_SDL2=OFF
cmake --build "$BUILD" --parallel "${X2ME_WEB_JOBS:-4}"

rm -rf "$DIST"
mkdir -p "$DIST"
cp "$ROOT/web/index.html" "$DIST/index.html"
for file in x2me.js x2me.wasm x2me.data; do
        if [ -f "$BUILD/$file" ]; then
                cp "$BUILD/$file" "$DIST/$file"
        fi
done
# Local game jars for ?jar= testing; web/jars/ is git-ignored so nothing
# copyrighted is ever committed.
if [ -d "$ROOT/web/jars" ]; then
        mkdir -p "$DIST/jars"
        cp "$ROOT"/web/jars/*.jar "$DIST/jars/" 2>/dev/null || true
fi
echo "[web] bundle ready: $DIST"
ls -lh "$DIST"
