# X2ME

A cross-platform J2ME (MIDP/CLDC) emulator built on
[miniJVM](https://github.com/digitalgust/miniJVM) and SDL2, with **no external
Java runtime**. Runs natively on Linux, Windows and macOS; the same port layer
targets Web (Emscripten/WebGL) in a later phase.

X2ME is derived from the excellent
[J2ME-Loader](https://github.com/nikita36078/J2ME-Loader) (Apache-2.0): its
portable J2ME API implementation is the reference for the Java layer, while the
Android launcher UI, Android rendering backend and Android lifecycle shell are
replaced.

**License:** GNU GPLv3. See [`LICENSE`](LICENSE) and [`NOTICE`](NOTICE) for the
upstream Apache-2.0 / MIT attribution.

---

## Status — phase 2 (external MIDlets)

Phase 2 turns X2ME from a fixed demo into a real MIDlet host: it loads an
external `.jar` (optionally with a `.jad`), reads the manifest, instantiates the
MIDlet and runs it against a portable MIDP 2.0 2D subset.

Verified headlessly with `tools/verify_phase2.sh`:

- `build/test/phase2.jar` is loaded through the miniJVM class loader; the
  MIDlet class comes from the jar, not from the emulator's own classpath.
- Manifest and JAD properties reach the MIDlet via `getAppProperty()`.
- PNG resources are read from the jar and decoded by `stb_image`.
- Text renders through an embedded bitmap font; `drawString` honours
  LEFT/RIGHT/HCENTER and TOP/BOTTOM/BASELINE anchors.
- All eight `drawRegion` transforms, `Sprite`, `TiledLayer`, `GameCanvas`,
  `fillArc`, `fillRoundRect`, `fillTriangle`, `drawArc`, clipping, translation
  and stroke styles render correctly.
- Key down/up/repeat reach `Canvas`/`GameCanvas`; `getKeyStates()` works.
- RMS records persist between runs in `./rms/<suite>/` (counter 1 → 2).

![Phase 2 acceptance screen](docs/phase2-screenshot.png)

Delivered in this phase:

- MIDlet suite loader: `x2me/suite/{SuiteLoader,SuiteInfo,MidletInfo,
  ManifestParser,SuiteContext}` (jar manifest + JAD merge, `MIDlet-N` parsing,
  per-suite data directories, resource lookup with classpath fallback).
- `x2me/Launcher`: instantiates the selected MIDlet, runs the frame loop,
  dispatches host key events and handles `notifyDestroyed()`.
- Portable LCDUI 2D: `Graphics` (primitives, regions, clipping, translate,
  text), `Image` (create/RGB/decode), `Font`, `Canvas`, `Display`,
  `Displayable`, `Command`, `CommandListener`, `GameCanvas`.
- `javax.microedition.lcdui.game`: `Layer`, `LayerManager`, `Sprite`,
  `TiledLayer` — the Android `Matrix` dependency in `Sprite` was removed.
- RMS: `RecordStore` and its implementation, with `FileRecordStoreManager`
  replacing Android's private-files storage.
- Native bridge: `decodeImage` via stb_image, framebuffer upload, event pump,
  key queue and a small `android.util.Log` shim for copied code.
- End-to-end test MIDlet (`tests/midlets/phase2`) and the headless verifier.

Phase 1 deliverables (workspace, licensing, `AUDIT.md`, `EXTRACTION_PLAN.md`,
CMake + miniJVM + SDL2 PoC) remain in place.

---

## Layout

```
CMakeLists.txt          cross-platform build (Linux/macOS/Windows/Emscripten)
cmake/MiniJVM.cmake     miniJVM static library target
src/main.cpp            host entry point, CLI, VM lifecycle
src/x2me_host.{h,cpp}   SDL2 window, ARGB framebuffer, input queue
src/x2me_port.{h,cpp}   JNI natives for x2me.port.Native (incl. stb_image decode)
java/src/javax/...      portable J2ME API subset (no Android imports)
java/src/x2me/...       launcher, suite loader, native bridge
java/src/android/util/Log.java   logging shim for copied J2ME-Loader code
java/src/com/example/poc/PocMidlet.java
tests/midlets/phase2/   acceptance MIDlet (jar + JAD + manifest)
tests/assets/           PNG sprites decoded from the jar
tools/build_jars.sh     builds minijvm_rt.jar + x2me.jar
tools/build_test_midlet.sh  builds build/test/phase2.jar
tools/verify_phase2.sh  headless end-to-end verification
tools/fetch_deps.sh     clones pinned miniJVM / J2ME-Loader revisions
deps/                   reference checkouts (not committed)
```

---

## Build

Prerequisites:

- CMake ≥ 3.16, Ninja or Make, a C/C++17 compiler
- SDL2 development files
- JDK (any recent version) + the Eclipse batch compiler `ecj` if the JDK is
  newer than 8 (miniJVM's bootstrap library redefines `java.*` classes)

```bash
# Debian/Ubuntu
sudo apt-get install build-essential cmake ninja-build libsdl2-dev \
                     openjdk-21-jdk-headless ecj
# macOS
brew install cmake sdl2 openjdk
```

Fetch the reference sources and build:

```bash
./tools/fetch_deps.sh
cmake -S . -B build -G Ninja -DCMAKE_BUILD_TYPE=Release
cmake --build build
```

The build produces `build/x2me`, `build/jars/minijvm_rt.jar` and
`build/jars/x2me.jar`.

---

## Run

```bash
# run the built-in Phase 1 demo
./build/x2me

# run an external MIDlet jar (first MIDlet-1 entry)
./build/x2me game.jar

# with a JAD, selecting the second MIDlet-2 entry
./build/x2me game.jar --jad game.jad --midlet 2

# headless CI run: 120 frames, BMP dump
SDL_VIDEODRIVER=dummy ./build/x2me game.jar --frames 120 --screenshot out.bmp
```

Options:

```
<jar>               MIDlet suite jar (positional; omit for the built-in demo)
--jad <path>        MIDlet descriptor (optional, merged over the manifest)
--midlet <n|class>  1-based MIDlet-<n> index or a class name
--boot-jar <path>   miniJVM bootstrap library   (default build/jars/minijvm_rt.jar)
--app-jar <path>    X2ME Java classes           (default build/jars/x2me.jar)
--width/--height    framebuffer size            (default 240x320)
--fps <n>           frame pacing target         (default 60)
--frames <n>        exit after n frames
--inject <script>   inject keys, e.g. "5:d:-4,10:u:-4" (d/u/r)
--screenshot <path> write final frame as BMP
```

Keys: arrows → `KEY_UP/DOWN/LEFT/RIGHT`, Space/Enter → `KEY_FIRE`, `0-9` →
`KEY_NUM0..9`, Esc → quit, F1/F2 → soft keys.

Expected output for an external suite:

```
[X2ME] host 240x320 video=dummy renderer=yes
[X2ME] 0.1.0-phase2 boot=.../minijvm_rt.jar classpath=.../x2me.jar:game.jar
[JAVA] suite: X2ME Phase2 Test 1.0 by X2ME
[JAVA] MIDlet-1 entries, running Phase 2 Test -> test.Phase2Midlet
[JAVA] [TEST] rms=1
[X2ME] frames=6 framebuffer 240x320 hash=0x... non-background=...
[X2ME] exit 0
```

### Phase 2 acceptance test

```bash
./tools/verify_phase2.sh
```

This builds the emulator and `build/test/phase2.jar`, runs the suite twice
headlessly with injected key events, and asserts on the logs and the resulting
framebuffer (text, sprites, all eight transforms, primitives, input indicators,
RMS counter 1 → 2). The second run's frame differs from the first by only the
RMS digit.

Runtime data:

```
./rms/<suite-id>/       RecordStore files (header + records)
./data/<suite-id>/      reserved for file connections
```

---

## Architecture

```
┌──────────────────────────────────────────────┐
│ MIDlet (user code, unmodified .jar)          │
├──────────────────────────────────────────────┤
│ x2me.Launcher + x2me.suite (Java)            │  java/src
│   jar manifest/JAD, MIDlet-N, resources      │
├──────────────────────────────────────────────┤
│ javax.microedition.lcdui / midlet / rms      │
│   Canvas, Graphics, Image, Font, Display     │
│   lcdui.game: Sprite, TiledLayer, GameCanvas │
│   RecordStore + FileRecordStoreManager       │
├──────────────────────────────────────────────┤
│ x2me.port.Native  (JNI)                      │
├──────────────────────────────────────────────┤
│ src/x2me_port.cpp   framebuffer, input, stb  │
│ src/x2me_host.cpp   SDL2 window / GL / audio │
├──────────────────────────────────────────────┤
│ miniJVM (C, static lib) + minijvm_rt.jar     │  deps/
└──────────────────────────────────────────────┘
```

Only `x2me_host.cpp` knows about the platform. Porting to Web means
implementing the same `Host` interface with Emscripten's SDL2 backend; the Java
layer and the JNI bridge stay untouched.

---

## Roadmap

| Phase | Scope |
|---|---|
| 1 | Audit, licensing, minimal `MIDlet`+`Canvas`+`Graphics`, miniJVM+SDL2 PoC ✅ |
| 2 | External jar/JAD loading, 2D graphics/images/text, input, game API, RMS ✅ |
| 3 | LCDUI widgets (List/TextBox/Form/Alert), soft-key UI, file connections |
| 4 | Audio (MMAPI + tones), timers, vendor APIs |
| 5 | M3G / Mascot Capsule / vendor 3D, Bluetooth/sensor stubs |
| Web | Emscripten host + WebGL presentation |

See [`EXTRACTION_PLAN.md`](EXTRACTION_PLAN.md) for the file-by-file order.

---

## Credits

- [J2ME-Loader](https://github.com/nikita36078/J2ME-Loader) — Apache-2.0,
  portable J2ME API reference.
- [miniJVM](https://github.com/digitalgust/miniJVM) — MIT, embeddable Java VM
  (includes OpenJDK-derived class library under Apache-2.0/GPLv2+CE and
  third-party components listed in `deps/miniJVM/NOTICE`).
- SDL2 — zlib license.

See [`NOTICE`](NOTICE) for the full attribution.
