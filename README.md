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

## Status — phase 5 (Web, desktop packaging, CI)

Phase 5 makes X2ME a genuinely cross-platform runtime:

- **WebAssembly** — the same C++/miniJVM/Java stack compiles with Emscripten
  to `x2me.js` + `x2me.wasm` + preloaded JARs. The Java loop is driven by
  `emscripten_set_main_loop`, so the browser stays responsive.
- **Browser loader** — drag-and-drop or pick a `.jar` (plus optional `.jad`)
  and it boots immediately. Physical keyboard, on-screen D-pad/softkeys and
  touch pointer input are all supported.
- **Persistent browser saves** — `/data` and `/rms` use IDBFS/IndexedDB, so
  JSR-75 files and RecordStore savegames survive reloads.
- **Desktop ergonomics** — jars are resolved next to the executable with
  `SDL_GetBasePath()` fallbacks (`share/x2me`, `jars`, macOS `Resources`), and
  dragging a `.jar` onto `x2me` / `x2me.exe` boots it.
- **Packaging/CI** — CMake FetchContent fallback for SDL2, Windows/macOS/Linux
  builds, and GitHub Actions artifacts for desktop + WebAssembly.

Phase 4 adds the 3D and pointer surface used by late-era J2ME games:

- **M3G 3D** — `javax.microedition.m3g` scene graph, camera, lights, mesh
  vertex/index/color buffers, textures, perspective/projection transforms and
  a software triangle rasterizer with z-buffering and clipping.
- **Mascot Capsule 3D** — `com.mascotcapsule.micro3d.v3` figures, textures,
  affine transforms and the `Graphics3D` raster path, including the built-in
  `drawCube`/`drawFigure` helpers.
- **Touch and pointer input** — `Canvas.hasPointerEvents()` /
  `hasPointerMotionEvents()`, `pointerPressed`/`pointerReleased`/
  `pointerDragged`, an SDL mouse/touch bridge and deterministic
  `--pointer` injection for headless tests.
- **JSR-75 FileConnection** — sandboxed per-suite `file:///` roots with
  create/read/write/list/delete, closed over the portable POSIX layer.
- **Portable GLES2/WebGL backend** — an optional native OpenGL ES 2.0 scene
  path with GLSL ES shaders and an offscreen render target; Emscripten maps
  the same entry points to WebGL1. The software rasterizer remains the
  guaranteed fallback.

Verified headlessly with `tools/verify_phase4.sh`: M3G textured triangles,
Mascot Capsule figures, injected pointer down/move/up, JSR-75 file I/O and the
GLES2 shader smoke triangle all produce asserted pixels and clean exits.

![Phase 4 acceptance screen](docs/phase4-screenshot.png)

Phase 3 completes the MIDP 2.0 surface that real 2D J2ME games rely on:

- **LCDUI widgets** — `Form`, `List`, `TextBox`, `Alert`, `StringItem`,
  `ImageItem`, `Gauge`, `TextField`, `Choice`, `ChoiceGroup`, plus the shared
  `Display`/`Displayable` soft-key bar, command menu and item focus handling.
- **Enhanced Canvas** — normal and fullscreen (`FullCanvas`) modes, command
  keys, arrows, fire, soft keys and key up/down/repeat dispatch.
- **Media API (MMAPI)** — `Manager`, `Player`, `PlayerListener`,
  `VolumeControl`, `ToneControl`, `MIDIControl`, `StopTimeControl`; WAV/PCM,
  MIDI and tone sequences are rendered by the SDL2 mixer.
- **Nokia API** — `FullCanvas`, `DirectGraphics`, `DirectUtils`,
  `DeviceControl` (vibration, lights, flip) and `com.nokia.mid.sound.Sound`
  (tone, WAV, MIDI, gain and state listeners).
- **Networking** — `javax.microedition.io` (`Connector`, `HttpConnection`,
  `StreamConnection`, …) is provided by the miniJVM runtime; verified end to
  end against a loopback HTTP server, with no Android class involved.

Verified headlessly with `tools/verify_phase3.sh`:

- Seven test MIDlets exercise audio (including Nokia `Sound`), `List`, `Form`,
  `Alert`, `TextBox`, the Nokia `FullCanvas`/`DirectGraphics` path, and
  `Connector`/`HttpConnection`.
- Audio lifecycle assertions cover `STARTED`/`STOPPED`/`CLOSED`, WAV duration,
  MIDI playback, tone sequences and silent handling of unknown formats.
- Soft-key command menus, item selection, text editing, gauge/choice state
  listeners and timed `Alert` dismissal all run through injected key events.
- Framebuffer assertions check the rendered widget chrome, gauge fill,
  polygons, text and colors, not just log strings.
- The verifier starts a local HTTP server, injects its URL through the JAD, and
  checks that `HttpConnection` returns 200 with the expected body.

![Phase 3 acceptance screen](docs/phase3-screenshot.png)

Phase 2 (external jar/JAD loading, 2D graphics/images/text, input, game API,
RMS) and Phase 1 (workspace, licensing, `AUDIT.md`, `EXTRACTION_PLAN.md`,
CMake + miniJVM + SDL2 PoC) remain in place and are still verified by
`tools/verify_phase2.sh`.

Delivered in phase 4:

- 3D: `javax.microedition.m3g.*` (`Graphics3D`, `World`, `Camera`, `Light`,
  `Mesh`, `VertexBuffer`, `IndexBuffer`, `Appearance`, `Texture2D`,
  `Transform`, `Loader`) and `com.mascotcapsule.micro3d.v3.*`
  (`Graphics3D`, `Figure`, `FigureLayout`, `Texture`, `Util3D`, `ActionTable`).
- Input: pointer events in `x2me.port.Native`, `Canvas` and `Display`, plus the
  SDL2 mouse/touch host bridge.
- Files: `javax.microedition.io.file.*` backed by `./data/<suite-id>/`.
- GLES2: `x2me.port.NativeGL` + `src/x2me_gl.cpp`, compiled when a GLES2
  library is found and falling back to a stub otherwise.
- Test harness: `tests/midlets/phase4`, `tools/build_phase4_midlet.sh`,
  `tools/verify_phase4.sh`.

Delivered in phase 3:

- LCDUI: `Display`, `Displayable`, `Canvas` fullscreen constructor, `Form`,
  `List`, `TextBox`, `Alert`, `AlertType`, `Item`, `StringItem`, `ImageItem`,
  `Gauge`, `TextField`, `Choice`, `ChoiceGroup` and the shared `Ui` helpers.
- Media: `javax.microedition.media.{Manager,Player,PlayerListener,Control,
  Controllable,DataSource,MediaException,TimeBase}`, controls and the native
  SDL2 mixer bridge (`x2me.port.Audio`).
- Nokia: `com.nokia.mid.ui.{FullCanvas,DirectGraphics,DirectGraphicsImp,
  DirectUtils,DeviceControl}` and `com.nokia.mid.sound.{Sound,SoundListener}`.
- Input: letter/punctuation keys are mapped in addition to arrows, fire,
  soft keys and the numeric keypad.
- Test harness: `tests/midlets/phase3`, `tools/build_phase3_midlet.sh`,
  `tools/verify_phase3.sh`.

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
tests/midlets/phase2/   external-MIDlet acceptance suite (jar + JAD + manifest)
tests/midlets/phase3/   LCDUI + media + Nokia acceptance suite
tests/midlets/phase4/   M3G + Mascot + touch + JSR-75 + GLES2 suite
tests/midlets/regress/  stack-overflow + re-entrant repaint regression suite
web/index.html          browser frontend: drag/drop, keypad, IDBFS
web/dist/               generated WebAssembly bundle (not committed)
tests/assets/           PNG sprites decoded from the jar
tools/build_jars.sh     builds minijvm_rt.jar + x2me.jar
tools/build_web.sh      Emscripten build → web/dist
tools/serve_web.py      static server with application/wasm + COOP/COEP
tools/build_test_midlet.sh  builds build/test/phase2.jar
tools/build_phase3_midlet.sh  builds build/test/phase3.jar
tools/build_phase4_midlet.sh  builds build/test/phase4.jar
tools/verify_phase2.sh  headless external-MIDlet verification
tools/verify_phase3.sh  headless LCDUI/media/Nokia verification
tools/verify_phase4.sh  headless M3G/Mascot/touch/JSR-75/GLES2 verification
tools/verify_regress.sh headless stack-overflow / repaint regression verification
tools/fetch_deps.sh     clones pinned miniJVM / J2ME-Loader revisions
patches/                local patches applied to the pinned deps
deps/                   reference checkouts (not committed)
```

---

## Build

Prerequisites:

- CMake ≥ 3.16, Ninja or Make, a C/C++17 compiler
- SDL2 development files (CMake can also fetch SDL2 automatically)
- JDK 8, or a newer JDK plus the Eclipse batch compiler `ecj` (miniJVM's
  bootstrap library redefines `java.*` classes)
- Emscripten/emsdk for the WebAssembly target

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
--pointer <script>  inject pointers, e.g. "2:d:40:60,4:m:80:120,6:u:80:120"
--screenshot <path> write final frame as BMP
```

Keys: arrows → `KEY_UP/DOWN/LEFT/RIGHT`, Space/Enter → `KEY_FIRE`, `0-9` →
`KEY_NUM0..9`, letters/punctuation → their ASCII codes (for `TextBox`), Esc →
quit, F1/F2 (or Z/X) → soft keys, Backspace → `KEY_CLEAR`.

Expected output for an external suite:

```
[X2ME] host 240x320 video=dummy renderer=yes
[X2ME] 0.1.0-phase5 boot=.../minijvm_rt.jar classpath=.../x2me.jar:game.jar
[JAVA] suite: X2ME Phase3 Test 1.0 by X2ME
[JAVA] MIDlet-1 entries, running Audio -> test.AudioMidlet
[JAVA] [TEST] tone=ok
[JAVA] [TEST] midi=ok
[X2ME] frames=8 framebuffer 240x320 hash=0x... non-background=...
[X2ME] exit 0
```

## Web build

Install the Emscripten SDK, then run:

```bash
source /path/to/emsdk/emsdk_env.sh
./tools/build_web.sh          # builds build-web and copies web/dist/
python3 tools/serve_web.py --port 12000
# open http://localhost:12000
```

`emcmake cmake` uses the Emscripten toolchain, links SDL2 through
`-sUSE_SDL=2`, preloads the two JARs into `/assets`, and exports
`x2me_boot_jar`, `x2me_key_event`, `x2me_web_key`, `x2me_pointer_event`,
`x2me_frame_count`, `x2me_framebuffer_ptr`, `x2me_set_screen_size` and
`x2me_detect_screen` for the frontend. The browser bundle includes `index.html`, `x2me.js`, `x2me.wasm` and
`x2me.data`; opening `index.html` through a local HTTP server is required
(browsers block `file://` workers/WebAssembly fetches).

The page starts the built-in PoC so the screen is alive immediately. Drop a
`.jar` anywhere, or use **Open .jar**; an optional `.jad` can be loaded
alongside it. `web/index.html` maps arrows/Enter to J2ME keys, shows a virtual
D-pad plus softkeys on small screens, forwards canvas pointer events, and
mounts IDBFS at `/data` + `/rms` for persistent savegames. For scripted tests,
append `?jar=jars/game.jar` (and optionally `?jad=/game.jad` and `?size=320x240`)
to boot a URL-served suite. Any `.jar` placed in `web/jars/` is copied into
`web/dist/jars/` by the build; that directory is git-ignored, so test games are
never committed.

### On-screen pad

Every pad button is a `pointerdown`/`pointerup` pair (with pointer capture)
that calls `x2me_web_key(keycode, down)` directly: no synthetic `KeyboardEvent`
is involved, so a lost focus, a scroll gesture or Android Chrome's input
handling cannot swallow a press. Releasing on `pointercancel`,
`lostpointercapture`, `blur` and a hidden tab means a key can never stay stuck
down. Presses are tracked per pointer id, so two thumbs on the D-pad and Fire
work at the same time.

### Threads, COOP/COEP and the screen size

Games commonly start a `java.lang.Thread` for their game loop, which miniJVM
maps to `pthread_create`, so the Web build is compiled with `-pthread`. That
requires `SharedArrayBuffer`, and therefore a cross-origin isolated page:
serve the bundle with

```
Cross-Origin-Opener-Policy: same-origin
Cross-Origin-Embedder-Policy: require-corp
```

`tools/serve_web.py` does that and sets `application/wasm` for the module.
`-sSTACK_SIZE` and `-sDEFAULT_PTHREAD_STACK_SIZE` are both 2 MB so a deep Java
call chain raises `java.lang.StackOverflowError` instead of overrunning the
native stack.

The screen defaults to 240×320 and can be changed from the **Screen** selector.
`x2me_detect_screen` reports the game's own preference when its manifest
carries a `Nokia-MIDlet-Original-Display-Size` or `MIDlet-Screen-Size`
attribute; the selector still wins. `?size=` is read by `main()` before SDL
starts, so an explicit size costs no resize and never flashes a second
geometry.

### Presentation and flicker

`Host::present()` copies the finished Java frame into one buffer and only then
uploads it to the streaming texture, so a half-painted frame is never visible.
It does not clear the renderer: the texture covers the whole target, and a
clear between the two presents is a black frame the browser can composite,
which reads as flicker. The page also pre-creates the WebGL context with
`preserveDrawingBuffer: true`; without it the browser may discard the drawing
buffer between two `SDL_RenderPresent` calls and show black.

WebGL only exists on the browser's main thread, so a game that repaints from a
Java `Thread` (1942 runs its whole loop in one) cannot upload its own frames.
`present()` records the frame and returns; the rAF loop calls
`flushPendingPresent()` on the main thread, which does the upload and blit.

`tools/web_probe.py` drives a headless Chromium over CDP to check a running
bundle: it prints the browser console and the page's console pane, evaluates
JS, and can save a screenshot.

```bash
python3 tools/web_probe.py 'http://127.0.0.1:12000/?jar=jars/2048.jar' \
    --wait 8 --expect 'suite: 2048' --screenshot /tmp/x2me.png
# a tunnel whose name the sandbox DNS cannot resolve yet:
python3 tools/web_probe.py 'https://<name>.trycloudflare.com/?jar=jars/2048.jar' \
    --map '<name>.trycloudflare.com:104.16.230.132' --wait 10
```

To try it on a phone, tunnel the local port:

```bash
cloudflared tunnel --url http://127.0.0.1:12000     # https://<name>.trycloudflare.com
```


## Desktop packaging

Both scripts build a Release binary, stage the two runtime JARs next to it, and
produce an archive under `dist/`:

```bash
# Linux: dist/X2ME-<version>-linux-<arch>.tar.gz
./tools/package.sh
# Windows: dist/X2ME-<version>-windows-<arch>.zip
pwsh ./tools/package.ps1
```

On macOS the same `tools/package.sh` creates `dist/X2ME.app` plus a zip; the
bundle keeps the binary in `Contents/MacOS` and the JARs in `Contents/Resources`,
which `executableBasePath()` already searches. The staged layout is:

```
X2ME-<version>-<os>-<arch>/
  bin/x2me
  share/x2me/minijvm_rt.jar
  share/x2me/x2me.jar
  share/doc/x2me/{README.md,LICENSE,NOTICE}
```

Linux packages expect the distro SDL2 runtime (or a static build when
available); Windows/macOS builds prefer the static SDL2 CMake target.

### Phase 4 acceptance test

```bash
./tools/verify_phase4.sh
```

This builds the emulator and `build/test/phase4.jar`, runs five test MIDlets
headlessly with injected pointer events, and asserts on logs and framebuffers:
M3G textured colors, the Mascot Capsule filled figure, pointer down/move/up,
JSR-75 create/read/list/delete, and the GLES2 shader smoke triangle (through
the SDL `offscreen` video driver).

### Phase 3 acceptance test

```bash
./tools/verify_phase3.sh
```

This builds the emulator and `build/test/phase3.jar`, runs seven test MIDlets
headlessly with injected key events, and asserts on logs and framebuffers:
audio lifecycles, `List`/`Form` selection and soft-key menus, `TextBox`
editing, timed `Alert` return, `Gauge`/`ChoiceGroup` state listeners, the Nokia
`FullCanvas`/`DirectGraphics` rendering path, and an HTTP GET through
`Connector` against a temporary local server.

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
./data/<suite-id>/      JSR-75 FileConnection sandbox per suite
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
| 3 | LCDUI widgets, soft-key UI, MMAPI audio, Nokia UI, timers, networking ✅ |
| 4 | M3G / Mascot Capsule / vendor 3D, touch input, JSR-75, GLES2 ✅ |
| 5 | Emscripten/WASM, desktop packaging, browser host, CI ✅ |
| 6 | Bluetooth/sensor stubs and deeper vendor APIs |
| 7 | RetroAchievements integration (planned) |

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
