#!/usr/bin/env bash
# Build a portable X2ME distribution for Linux or macOS.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BUILD_DIR="${1:-$ROOT/build}"
OUT_DIR="${2:-$ROOT/dist}"
VERSION="$(sed -n 's/^project(X2ME VERSION \([0-9.]*\).*/\1/p' "$ROOT/CMakeLists.txt" | head -1)"
VERSION="${VERSION:-0.1.0}"
OS="$(uname -s | tr '[:upper:]' '[:lower:]')"
ARCH="$(uname -m)"
NAME="X2ME-${VERSION}-${OS}-${ARCH}"
STAGE="$OUT_DIR/$NAME"

mkdir -p "$OUT_DIR"
cmake -S "$ROOT" -B "$BUILD_DIR" -DCMAKE_BUILD_TYPE=Release
cmake --build "$BUILD_DIR" --config Release --parallel
rm -rf "$STAGE"
cmake --install "$BUILD_DIR" --prefix "$STAGE" --config Release >/dev/null

if [ "$OS" = "darwin" ]; then
	APP="$OUT_DIR/X2ME.app"
	rm -rf "$APP"
	mkdir -p "$APP/Contents/MacOS" "$APP/Contents/Resources"
	cp "$STAGE/bin/x2me" "$APP/Contents/MacOS/x2me"
	cp "$STAGE/share/x2me/"*.jar "$APP/Contents/Resources/"
	cp "$STAGE/share/doc/x2me/"* "$APP/Contents/Resources/" 2>/dev/null || true
	sed "s/@X2ME_VERSION@/$VERSION/g" "$ROOT/cmake/Info.plist.in" > "$APP/Contents/Info.plist"
	chmod +x "$APP/Contents/MacOS/x2me"
	if command -v otool >/dev/null 2>&1; then
		mkdir -p "$APP/Contents/Frameworks"
		otool -L "$APP/Contents/MacOS/x2me" | awk 'NR > 1 { print $1 }' | while read -r lib; do
			case "$lib" in
			/opt/homebrew/*|/usr/local/*)
				cp "$lib" "$APP/Contents/Frameworks/"
				install_name_tool -change "$lib" "@executable_path/../Frameworks/$(basename "$lib")" "$APP/Contents/MacOS/x2me"
				;;
			esac
		done
	fi
	rm -rf "$STAGE"
	ditto -c -k --sequesterRsrc --keepParent "$APP" "$OUT_DIR/$NAME.zip"
	echo "macOS app: $OUT_DIR/X2ME.app"
	echo "archive:   $OUT_DIR/$NAME.zip"
else
	cp "$ROOT/LICENSE" "$STAGE/share/doc/x2me/" 2>/dev/null || true
	cp "$ROOT/NOTICE" "$STAGE/share/doc/x2me/" 2>/dev/null || true
	tar -C "$OUT_DIR" -czf "$OUT_DIR/$NAME.tar.gz" "$NAME"
	echo "directory: $STAGE"
	echo "archive:   $OUT_DIR/$NAME.tar.gz"
fi
