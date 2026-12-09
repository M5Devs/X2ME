#!/usr/bin/env bash
# Builds the Phase 4 acceptance MIDlet jar (tests/midlets/phase4).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="$ROOT/tests/midlets/phase4"
OUT="$ROOT/build/test"
CLASSES="$OUT/phase4-classes"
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

jar cfm "$OUT/phase4.jar" "$SRC/MANIFEST.MF" -C "$CLASSES" .
cp "$SRC/phase4.jad" "$OUT/phase4.jad"
SIZE=$(wc -c < "$OUT/phase4.jar")
sed -i.bak "s/^MIDlet-Jar-Size: .*/MIDlet-Jar-Size: $SIZE/" "$OUT/phase4.jad" 2>/dev/null || true
rm -f "$OUT/phase4.jad.bak"
echo "[phase4-midlet] $OUT/phase4.jar ($SIZE bytes)"
