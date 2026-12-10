#!/usr/bin/env bash
# Builds the regression MIDlets in tests/midlets/regress:
#   regress.jar       - re-entrant repaint() / graphics state reset
#   stackoverflow.jar - runaway recursion must raise StackOverflowError
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SRC="$ROOT/tests/midlets/regress"
OUT="$ROOT/build/test"
CLASSES="$OUT/regress-classes"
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

jar cfm "$OUT/regress.jar" "$SRC/MANIFEST.MF" -C "$CLASSES" .
cp "$SRC/regress.jad" "$OUT/regress.jad"

# Same classes, a manifest that also advertises a 320x240 screen so the host's
# screen-size hint parsing is exercised.
sed 's/^MIDlet-1: .*/MIDlet-1: Stack Overflow Regression, , test.StackOverflowMidlet/' \
        "$SRC/MANIFEST.MF" | sed -e '/^[[:space:]]*$/d' > "$OUT/stackoverflow-manifest.mf"
printf 'X2ME-Screen-Size: 320x240\n' >> "$OUT/stackoverflow-manifest.mf"
jar cfm "$OUT/stackoverflow.jar" "$OUT/stackoverflow-manifest.mf" -C "$CLASSES" .
rm -f "$OUT/stackoverflow-manifest.mf"

SIZE=$(wc -c < "$OUT/regress.jar")
sed -i.bak "s/^MIDlet-Jar-Size: .*/MIDlet-Jar-Size: $SIZE/" "$OUT/regress.jad"
rm -f "$OUT/regress.jad.bak"

# Same classes with the keypad MIDlet as the entry point, so the harness can
# inject the codes the web keypad sends.
sed 's/^MIDlet-1: .*/MIDlet-1: Key Map Regression, , test.KeyMapMidlet/' \
        "$SRC/MANIFEST.MF" > "$OUT/keymap-manifest.mf"
jar cfm "$OUT/keymap.jar" "$OUT/keymap-manifest.mf" -C "$CLASSES" .
rm -f "$OUT/keymap-manifest.mf"

echo "[regress-midlet] $OUT/regress.jar ($SIZE bytes)"
