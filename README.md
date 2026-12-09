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

## Status — phase 1 (proof of concept)

Phase 1 proves the full stack end to end:

```
MIDlet.java  →  Canvas/Graphics  →  x2me.port.Native (JNI)  →  SDL2 framebuffer
```

Verified locally: a MIDlet paints 8 colour bars, a border and a moving square
into a 240×320 ARGB framebuffer that SDL2 presents in a window (or saves as BMP
under the headless driver).

![Phase 1 PoC](docs/poc-screenshot.png)

Delivered in this phase:

- Workspace layout, GPLv3 `LICENSE`, `NOTICE`, dependency fetch script.
- [`AUDIT.md`](AUDIT.md): Android dependency audit of J2ME-Loader
  (664 files scanned; 116 of 599 runtime files touch Android; 190 distinct
  symbols; launcher UI separated out).
- [`EXTRACTION_PLAN.md`](EXTRACTION_PLAN.md): what was extracted, the rules for
  `java/src/`, and the phase 2–5 order.
- A minimal, Android-free Java subset: `MIDlet`, `Display`, `Displayable`,
  `Canvas`, `Graphics`, `Image`, `Font`, `Screen`, `Command`, `CommandListener`.
- CMake build that compiles miniJVM as a static library and links it with SDL2.
- `src/main.cpp` host: boots miniJVM, registers the native port, runs a MIDlet,
  pumps SDL events and presents frames.

---

## Layout

```
CMakeLists.txt          cross-platform build (Linux/macOS/Windows/Emscripten)
cmake/MiniJVM.cmake     miniJVM static library target
src/main.cpp            host entry point, CLI, VM lifecycle
src/x2me_host.{h,cpp}   SDL2 window, ARGB framebuffer, input queue
src/x2me_port.{h,cpp}   JNI natives for x2me.port.Native
java/src/javax/...      portable J2ME API subset (no Android imports)
java/src/x2me/...       launcher + native bridge
java/src/com/example/poc/PocMidlet.java
tools/build_jars.sh     builds minijvm_rt.jar + x2me.jar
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
# windowed (480×640 window, 240×320 logical framebuffer)
./build/x2me

# headless CI run: 120 frames, BMP dump
SDL_VIDEODRIVER=dummy ./build/x2me --frames 120 --screenshot poc.bmp
```

Options:

```
--boot-jar <path>   miniJVM bootstrap library   (default build/jars/minijvm_rt.jar)
--app-jar <path>    X2ME Java classes           (default build/jars/x2me.jar)
--midlet <class>    MIDlet to launch            (default com.example.poc.PocMidlet)
--width/--height    framebuffer size            (default 240x320)
--frames <n>        exit after n frames
--screenshot <path> write final frame as BMP
```

Keys: arrows → `KEY_UP/DOWN/LEFT/RIGHT`, Space/Enter → `KEY_FIRE`, `0-9` →
`KEY_NUM0..9`, Esc → quit, F1/F2 → soft keys.

Expected output:

```
[X2ME] 0.1.0-phase1 booting: boot=.../minijvm_rt.jar app=.../x2me.jar midlet=com.example.poc.PocMidlet
[X2ME] host 240x320 video=dummy renderer=yes
[JAVA] X2ME: launching com.example.poc.PocMidlet
[JAVA] PocMidlet.startApp
[JAVA] X2ME: frame loop finished after 120 frames
[X2ME] framebuffer 240x320 hash=0x... non-background=72189
[X2ME] screenshot written: poc.bmp
[X2ME] exit 0
```

---

## Architecture

```
┌──────────────────────────────────────────────┐
│ MIDlet (user code, unmodified .jar)          │
├──────────────────────────────────────────────┤
│ javax.microedition.lcdui / midlet  (Java)    │  java/src
│   Canvas, Graphics, Image, Font, Display     │
├──────────────────────────────────────────────┤
│ x2me.port.Native  (11 native methods)        │  JNI
├──────────────────────────────────────────────┤
│ src/x2me_port.cpp   framebuffer + input      │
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
| 2 | Text rendering, MIDlet suite loading (jar/manifest/classloader), image decode |
| 3 | LCDUI widgets, game API, soft keys |
| 4 | RMS, file connections, audio (MMAPI + tones), vendor APIs |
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
