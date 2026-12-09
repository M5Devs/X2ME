# Core Java Extraction Plan

This document records what was extracted in phase 1, the rules the Java layer
must follow, and the order in which the rest of J2ME-Loader's runtime will be
brought over.

---

## 1. Rules for `java/src/`

1. **No `android.*` / `androidx.*` imports.** The Java layer compiles against
   the miniJVM bootstrap class library only (Java 8 class files, `--release 8`).
2. **One native door.** Platform services are reached exclusively through
   `x2me.port.Native` (see `java/src/x2me/port/Native.java`). Adding a platform
   feature means adding a method there and a matching entry in
   `src/x2me_port.cpp`.
3. **API shape is preserved.** Public/protected signatures of
   `javax.microedition.*` match MIDP so that unmodified MIDlet jars link.
   J2ME-Loader deviates in one place we keep: `MIDlet.startApp/pauseApp/
   destroyApp` are `public abstract` so the host can drive the lifecycle.
4. **Provenance is explicit.** Files copied from J2ME-Loader keep their
   Apache-2.0 header; files rewritten for X2ME carry the Apache header plus a
   `MODIFIED FOR X2ME:` note describing what changed (Apache-2.0 §4(b)).
5. **No Android UI types.** No `Activity`, `Fragment`, `View`, `Dialog`,
   `SharedPreferences`. Displayables are model objects painted by the host.

---

## 2. What phase 1 delivers

| X2ME file | Origin | Status |
|---|---|---|
| `javax/microedition/midlet/MIDlet.java` | J2ME-Loader, adapted | Lifecycle + app properties; `platformRequest` deferred |
| `javax/microedition/midlet/MIDletStateChangeException.java` | J2ME-Loader, adapted | Copied |
| `javax/microedition/lcdui/Display.java` | J2ME-Loader, rewritten | Headless display manager; no Android dialogs |
| `javax/microedition/lcdui/Displayable.java` | J2ME-Loader, rewritten | Title/size/commands; no View plumbing |
| `javax/microedition/lcdui/Screen.java` | J2ME-Loader, rewritten | Empty base (widgets come later) |
| `javax/microedition/lcdui/Canvas.java` | J2ME-Loader, rewritten | Keys, game actions, `paint(Graphics)`; no GLSurfaceView |
| `javax/microedition/lcdui/Graphics.java` | J2ME-Loader, rewritten | Software raster: color, clip, translate, lines, rects, images, RGB blit |
| `javax/microedition/lcdui/Image.java` | J2ME-Loader, rewritten | ARGB `int[]` mutable/immutable images |
| `javax/microedition/lcdui/Font.java` | J2ME-Loader, rewritten | Placeholder metrics until the glyph backend lands |
| `javax/microedition/lcdui/Command.java`, `CommandListener.java` | J2ME-Loader, adapted | Minimal command model |
| `x2me/port/Native.java` | new | 11 native methods (screen, fill, line, RGB, present, events, keys, ticks, log, quit) |
| `x2me/Launcher.java` | new | Single-threaded frame loop + input dispatch |
| `com/example/poc/PocMidlet.java` | new | Smoke-test MIDlet (color bars, border, animated square) |

**Not copied yet:** everything listed in §3. The minimal subset is intentional:
`Canvas`, `Graphics`, `Image` and `Font` are the four classes that are welded
to `android.graphics`/`android.opengl`, so they were re-implemented against the
port layer instead of being copied. The ~483 Android-free files (see
`AUDIT.md` §6) can be copied verbatim when their turn comes.

---

## 3. Extraction order

### Phase 2 — text + suite loading (next)

1. `javax/microedition/lcdui.Font` → glyph atlas in `src/font.cpp`
   (embedded 5×7 / 8×8 bitmap font, then SDL_ttf or stb_truetype).
   `Graphics.drawString/drawChar/drawChars/drawSubstring` become real.
2. `javax/microedition/shell/MicroLoader` → `x2me/suite/SuiteLoader.java`:
   - read `.jar` via `java.util.zip` (miniJVM has `java.util.zip`),
   - parse `META-INF/MANIFEST.MF` (MIDlet-Name, MIDlet-Version,
     MIDlet-1..N, MicroEdition-Profile/Configuration),
   - build a `ClassLoader` over the jar (miniJVM supports custom loaders),
   - replace `ru.playsoftware...AppItem` with a small `SuiteInfo` record.
3. `javax/microedition/lcdui/Display` → app-property + `startApp` orchestration.
4. `Image.createImage(String)` / `createImage(byte[])` → PNG/JPEG decode in the
   port layer (stb_image or SDL_image), then `Native.createImageFromRGBA`.

### Phase 3 — widgets and game API

Copy/port in this order (API shells first, canvas rendering second):

1. `lcdui.Item`, `StringItem`, `ImageItem`, `Spacer`, `CustomItem`
2. `lcdui.Form`, `lcdui.List`, `lcdui.TextBox`, `lcdui.TextField`,
   `lcdui.ChoiceGroup`, `lcdui.Gauge`, `lcdui.DateField`, `lcdui.Alert`
3. `lcdui.game.{GameCanvas, Layer, Sprite, TiledLayer}` — replace
   `android.graphics.Matrix` with 2×3 fixed-point transforms.
4. Soft keys / commands: draw them in the host (SDL overlay), keep
   `Command`/`CommandListener` semantics.

### Phase 4 — storage, audio, vendor APIs

1. `javax.microedition.rms.*` (copy; swap `AndroidRecordStoreManager` for a
   `FileRecordStoreManager` rooted in the suite data dir).
2. `org.microemu.cldc.file.FileSystemFileConnection` → POSIX/Win32 paths.
3. `javax.microedition.media` → SDL audio mixer; copy `media.tone.*` and
   `ru.woesss.j2me.mmapi.*` with a logging shim.
4. Vendor audio: `com.siemens.mp.media`, `com.vodafone.v10.sound`,
   `com.kddi.media`, `com.samsung.util.AudioClip`, `com.nokia.mid.sound`,
   `com.motorola.midi` (all Android-free or `Log`-only).
5. `javax.bluetooth`, `javax.microedition.sensor`, `location` → stubs with a
   pluggable provider interface.

### Phase 5 — 3D

1. `javax.microedition.m3g` (34 files, only `Graphics3D` is Android-bound) →
   software renderer first, GLES2 later.
2. Mascot Capsule: `com.mascotcapsule.micro3d.v3` (pure) + `ru.woesss.j2me.micro3d`
   (replace `Bitmap`/`GLU`/`SparseIntArray`).
3. Vendor 3D: `com.motorola.graphics.j3d`, `com.vodafone.v10.graphics.j3d`,
   `com.motorola.iden.micro3d`, `com.jblend.graphics.j3d` — all pure math.

### Web target (parallel track)

The port layer is the only platform-specific surface. An Emscripten build
needs `src/x2me_host_web.cpp` implementing the same `Host` interface with
`SDL_VIDEODRIVER=emscripten`, an async main loop (`emscripten_set_main_loop`),
and `Native.pumpEvents()` returning 0 forever. No Java changes.

---

## 4. Copy procedure for an Android-free file

```bash
SRC=deps/J2ME-Loader/app/src/main/java
cp "$SRC/javax/microedition/rms/RecordStore.java" java/src/javax/microedition/rms/
# then:
#   1. keep the Apache-2.0 header,
#   2. add "MODIFIED FOR X2ME:" only if the file changes,
#   3. replace any android import (should be none for §6 candidates),
#   4. add the file to the extraction table above,
#   5. run tools/build_jars.sh and cmake --build build.
```

`tools/build_jars.sh` compiles `java/src/**/*.java` with `--release 8`, so any
Android import fails the build immediately — the rule is enforced, not just
documented.

---

## 5. Test strategy

- **Java API tests**: plain `main()` test classes compiled into `x2me.jar`
  (miniJVM has no JUnit). `tools/verify_phase2.sh` now drives a real MIDlet jar
  through the emulator instead.
- **Native tests**: `x2me --frames N --screenshot out.bmp` in CI (headless
  `SDL_VIDEODRIVER=dummy`), asserting the framebuffer hash changes between
  frames and contains the expected color count.
- **Golden frames**: keep small BMP fixtures under `tests/fixtures/` once the
  rasterizer stabilizes.

---

## 6. Phase 2 result

Phase 2 is complete at this commit. The portable runtime now covers:

| Area | Files |
|---|---|
| Suite loading | `java/src/x2me/suite/*`, `java/src/x2me/Launcher.java` |
| 2D graphics | `lcdui/{Graphics,Image,Font,Canvas,Display,Displayable,BitmapFont}.java` |
| Game API | `lcdui/game/{Layer,LayerManager,Sprite,TiledLayer,GameCanvas}.java` |
| RMS | `rms/*`, `rms/impl/*` (Android storage replaced by `FileRecordStoreManager`) |
| Shims | `android/util/Log`, `androidx/annotation/*` |

Verification: `./tools/verify_phase2.sh` builds and runs `tests/midlets/phase2`
twice, injecting key events, and asserts on logs plus framebuffer content
(suite loading, manifest/JAD properties, text anchors, eight region transforms,
sprites, tiles, primitives, key indicators, RMS persistence and enumeration).

Deferred: LCDUI widgets (List/TextBox/Form/Alert), file connections, audio,
MMAPI, vendor APIs, 3D (M3G/Mascot Capsule), Bluetooth/sensors.
