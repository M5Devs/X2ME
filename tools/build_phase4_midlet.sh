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

SOURCES=()
while IFS= read -r file; do
        SOURCES+=("$file")
done < <(find "$SRC/src" -name '*.java' | sort)
JAVAC_MAJOR="$(javac -version 2>&1 | sed -E 's/.* ([0-9]+)(\..*)?/\1/')"
if [ "$JAVAC_MAJOR" -le 8 ] 2>/dev/null; then
        javac -source 1.8 -target 1.8 -Xlint:-options -cp "$X2ME_JAR:$BOOT_JAR" -d "$CLASSES" "${SOURCES[@]}"
else
        javac --release 8 -Xlint:-options -cp "$X2ME_JAR:$BOOT_JAR" -d "$CLASSES" "${SOURCES[@]}"
fi

jar cfm "$OUT/phase4.jar" "$SRC/MANIFEST.MF" -C "$CLASSES" .
cp "$SRC/phase4.jad" "$OUT/phase4.jad"
SIZE=$(wc -c < "$OUT/phase4.jar")
sed -i.bak "s/^MIDlet-Jar-Size: .*/MIDlet-Jar-Size: $SIZE/" "$OUT/phase4.jad" 2>/dev/null || true
rm -f "$OUT/phase4.jad.bak"
echo "[phase4-midlet] $OUT/phase4.jar ($SIZE bytes)"
