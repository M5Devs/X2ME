#!/usr/bin/env bash
# Builds the Phase 3 acceptance MIDlet jar (tests/midlets/phase3).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="$ROOT/tests/midlets/phase3"
OUT="$ROOT/build/test"
CLASSES="$OUT/phase3-classes"
X2ME_JAR="$ROOT/build/jars/x2me.jar"
BOOT_JAR="$ROOT/build/jars/minijvm_rt.jar"

if [[ ! -f "$X2ME_JAR" ]]; then
        echo "error: $X2ME_JAR missing; run tools/build_jars.sh first" >&2
        exit 1
fi

rm -rf "$CLASSES"
mkdir -p "$CLASSES"

mapfile -t SOURCES < <(find "$SRC/src" -name '*.java' | sort)
javac --release 8 -Xlint:-options -cp "$X2ME_JAR:$BOOT_JAR" -d "$CLASSES" "${SOURCES[@]}"

jar cfm "$OUT/phase3.jar" "$SRC/MANIFEST.MF" -C "$CLASSES" .
cp "$SRC/phase3.jad" "$OUT/phase3.jad"
SIZE=$(wc -c < "$OUT/phase3.jar")
sed -i.bak "s/^MIDlet-Jar-Size: .*/MIDlet-Jar-Size: $SIZE/" "$OUT/phase3.jad" 2>/dev/null || true
rm -f "$OUT/phase3.jad.bak"
echo "[phase3-midlet] $OUT/phase3.jar ($SIZE bytes)"
