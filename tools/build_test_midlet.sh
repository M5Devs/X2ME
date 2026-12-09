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

SOURCES=()
while IFS= read -r file; do
        SOURCES+=("$file")
done < <(find "$SRC/src" -name '*.java' | sort)

JAVAC_MAJOR="$(javac -version 2>&1 | sed -E 's/.* ([0-9]+)(\..*)?/\1/')"
if [ "$JAVAC_MAJOR" -le 8 ] 2>/dev/null; then
        javac -source 1.8 -target 1.8 -Xlint:-options -cp "$X2ME_JAR" -d "$CLASSES" "${SOURCES[@]}"
else
        javac --release 8 -Xlint:-options -cp "$X2ME_JAR" -d "$CLASSES" "${SOURCES[@]}"
fi

cp "$ROOT"/tests/assets/*.png "$CLASSES"/

jar cfm "$OUT/phase2.jar" "$SRC/MANIFEST.MF" -C "$CLASSES" .
cp "$SRC/phase2.jad" "$OUT/phase2.jad"

SIZE=$(wc -c < "$OUT/phase2.jar")
sed -i.bak "s/^MIDlet-Jar-Size: .*/MIDlet-Jar-Size: $SIZE/" "$OUT/phase2.jad"
rm -f "$OUT/phase2.jad.bak"

echo "[test-midlet] $OUT/phase2.jar ($SIZE bytes)"
jar tf "$OUT/phase2.jar" | sed 's/^/  /'
