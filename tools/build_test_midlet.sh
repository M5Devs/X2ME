#!/usr/bin/env bash
# Builds the Phase 2 acceptance MIDlet jar (tests/midlets/phase2).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="$ROOT/tests/midlets/phase2"
OUT="$ROOT/build/test"
CLASSES="$OUT/classes"
X2ME_JAR="$ROOT/build/jars/x2me.jar"

if [[ ! -f "$X2ME_JAR" ]]; then
	echo "error: $X2ME_JAR missing; run tools/build_jars.sh first" >&2
	exit 1
fi

rm -rf "$CLASSES"
mkdir -p "$CLASSES"

mapfile -t SOURCES < <(find "$SRC/src" -name '*.java' | sort)
javac --release 8 -Xlint:-options -cp "$X2ME_JAR" -d "$CLASSES" "${SOURCES[@]}"

cp "$ROOT"/tests/assets/*.png "$CLASSES"/

jar cfm "$OUT/phase2.jar" "$SRC/MANIFEST.MF" -C "$CLASSES" .
cp "$SRC/phase2.jad" "$OUT/phase2.jad"

SIZE=$(wc -c < "$OUT/phase2.jar")
sed -i.bak "s/^MIDlet-Jar-Size: .*/MIDlet-Jar-Size: $SIZE/" "$OUT/phase2.jad"
rm -f "$OUT/phase2.jad.bak"

echo "[test-midlet] $OUT/phase2.jar ($SIZE bytes)"
jar tf "$OUT/phase2.jar" | sed 's/^/  /'
