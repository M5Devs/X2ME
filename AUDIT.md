# Android Dependency Audit — J2ME-Loader

**Audited revision:** `nikita36078/J2ME-Loader` @ `776f13e` (shallow clone, 2026-12-09)
**Companion JVM:** `digitalgust/miniJVM` @ `3183380`
**Scope:** every `.java` file under `app/src/main/java` (664 files), split into the
J2ME runtime layer and the Android launcher UI.

---

## 1. Method

The audit is a static scan of `import` statements plus a manual read of the
classes that define the J2ME execution path. Reproduce with:

```bash
cd deps/J2ME-Loader/app/src/main/java
# files per package, and how many of them import android/androidx
grep -rlE '^import (static )?(android|androidx)\.' . --include=*.java
# distinct symbols
grep -rhoE '^import (static )?((android|androidx)\.[A-Za-z0-9_.]+)' . --include=*.java \
  | sed 's/^import \(static \)\?//' | sort -u
```

Counts below are exact for this revision. `android.util.Log` and the
`androidx.annotation.*` markers are counted as dependencies, but they are
mechanical to replace (a logging shim and no-op annotations).

---

## 2. Headline numbers

| Metric | Runtime layer | Launcher UI (`ru.playsoftware.*`) | Total |
|---|---:|---:|---:|
| Java files | **599** | **65** | 664 |
| Files importing `android.*` / `androidx.*` | **116** | 53 | 169 |
| Import statements | **528** | 493 | 1021 |
| Distinct Android symbols | **190** (144 `android.*` + 46 `androidx.*`) | 160 | — |

**Conclusion up front:** the J2ME API surface is largely portable. Only 19% of
runtime files (116/599) touch Android at all, and most of those touch it in a
thin, replaceable way. The genuinely Android-shaped subsystems are:

1. LCDUI rendering (`Graphics`, `Canvas`, `Image`, `Font`, `Displayable` views),
2. input (`KeyMapper`, `VirtualKeyboard`, `Canvas` key/motion handling),
3. media playback and camera (`android.media.*`, `androidx.camera.*`),
4. Bluetooth (JSR-82 mapped onto `android.bluetooth.*`),
5. the MIDlet shell (`MicroActivity`, `MidletThread`, `AppClassLoader`).

The launcher (`ru.playsoftware.j2meloader`, 65 files, 493 Android imports) is
the Android app UI (activities, fragments, preferences, app list, crash
reporter). It is **discarded** in X2ME and replaced by the SDL2 host.

---

## 3. Package inventory (runtime layer)

`android` = number of files in the package importing `android.*`/`androidx.*`.

| Package | Files | android | Pure | Role |
|---|---:|---:|---:|---|
| `javax.microedition.lcdui` | 30 | 24 | 6 | UI toolkit: `Canvas`, `Graphics`, `Image`, `Font`, `Display`, items |
| `javax.microedition.lcdui.graphics` | 4 | 4 | 0 | Android GLSurfaceView rendering backend |
| `javax.microedition.lcdui.keyboard` | 4 | 4 | 0 | Android key/motion mapping + virtual keyboard |
| `javax.microedition.lcdui.list` | 5 | 5 | 0 | Android widget adapters for `List`/`ChoiceGroup` |
| `javax.microedition.lcdui.commands` | 2 | 2 | 0 | Android soft-key bar |
| `javax.microedition.lcdui.overlay` | 4 | 3 | 1 | FPS/overlay views |
| `javax.microedition.lcdui.event` | 7 | 2 | 5 | Event queue (`Log` only) |
| `javax.microedition.lcdui.game` | 5 | 1 | 4 | `Sprite`/`Layer`/`TiledLayer`/`GameCanvas` |
| `javax.microedition.midlet` | 2 | 1 | 1 | `MIDlet` lifecycle |
| `javax.microedition.shell` | 5 | 5 | 0 | Android Activity + MIDlet thread host |
| `javax.microedition.util` | 6 | 3 | 3 | `ContextHolder`, vibration, activity results |
| `javax.microedition.rms` | 10 | 0 | 10 | Record store API (pure) |
| `javax.microedition.rms.impl` | 5 | 2 | 3 | Record store backend (`Log` only) |
| `javax.microedition.media` | 19 | 9 | 10 | MMAPI players (`android.media.*`) |
| `javax.microedition.media.tone` | 13 | 3 | 10 | Tone sequence player (`Log` only) |
| `javax.microedition.media.control` | 12 | 0 | 12 | Control interfaces (pure) |
| `javax.microedition.sensor` | 21 | 1 | 20 | Sensor API + `AndroidSensorManager` |
| `javax.microedition.location` | 15 | 2 | 13 | Location API + Android provider |
| `javax.microedition.m3g` | 34 | 1 | 33 | M3G API (only `Graphics3D` binds Bitmap) |
| `javax.microedition.pim` | 14 | 0 | 14 | PIM API (pure) |
| `javax.microedition.io` (+ `io.file`) | 24 | 0 | 24 | GCF interfaces (pure) |
| `javax.microedition.amms` (+ subpkgs) | 46 | 0 | 46 | AMMS interfaces (pure) |
| `javax.microedition.content` | 8 | 0 | 8 | Content handler API (pure) |
| `javax.microedition.pki` | 2 | 0 | 2 | Certificate API (pure) |
| `javax.bluetooth` | 16 | 5 | 11 | JSR-82 over `android.bluetooth.*` |
| `javax.obex` | 8 | 0 | 8 | OBEX (pure) |
| `javax.wireless.messaging` | 8 | 1 | 7 | WMA (`NonNull` annotation only) |
| `org.microemu.cldc.*` | 33 | 7 | 26 | CLDC connections (sockets, http, file, bt, sensor) |
| `ru.woesss.j2me.micro3d` | 14 | 8 | 6 | Mascot Capsule renderer (Bitmap/GLU) |
| `ru.woesss.j2me.mmapi` (+ subpkgs) | 13 | 4 | 9 | MMAPI backend (`Log`/`Keep` only) |
| `com.mascotcapsule.micro3d.v3` | 11 | 0 | 11 | Mascot Capsule API (pure math) |
| `com.motorola.*` (j3d, iden micro3d, midi, funlight) | 33 | 0 | 33 | Vendor 3D/audio APIs (pure) |
| `com.siemens.mp.*` | 38 | 2 | 36 | Siemens extensions (SparseArray/annotation) |
| `com.nokia.mid.*` (ui, sound, m3d, payment) | 24 | 9 | 15 | Nokia UI/M3D/sound |
| `com.vodafone.*` (j3d, media, util) | 29 | 1 | 28 | Vodafone 3D/audio (`ImageEncoder` Bitmap) |
| `com.jblend.*` (graphics/j3d, media, io) | 24 | 1 | 23 | JBlend 3D/audio (annotation only) |
| `com.j_phone.*`, `com.kddi.*`, `com.mexa.*`, `com.mot.*`, `com.samsung.*`, `com.sprintpcs.*`, `com.sun.*`, `com.sonyericsson.*`, `mmpp.*` | 35 | 3 | 32 | Other vendor APIs |

**Launcher UI (discard):** `ru.playsoftware.j2meloader` — 65 files:
`config` (16), `util` (14), `crashes` (4) + `crashes/models` (7), `applist` (5),
`appsdb` (4), `settings` (5), `info` (4), `filepicker` (2), plus root/`base`/
`storage` (4).

---

## 4. Android API surface, by layer

### 4.1 Runtime / lifecycle

| File | Android dependency | Verdict |
|---|---|---|
| `javax.microedition.shell.MicroActivity` | 44 symbols: `AppCompatActivity`, `Bundle`, `WindowInsets*`, `PreferenceManager`, `EditText`, `Toast`, … | **Discard.** Replace with `x2me.Launcher` + SDL2 window. |
| `javax.microedition.shell.MidletThread` | `Handler`, `HandlerThread`, `Message`, `Process`, `Log` | **Rewrite.** miniJVM owns Java threads; the host loop drives frames. |
| `javax.microedition.shell.MidletSystem` | `TextUtils`, `Log`, `@Keep` | **Rewrite** (trivial). |
| `javax.microedition.shell.AppClassLoader` | `Log` | **Rewrite** (trivial). |
| `javax.microedition.shell.MicroLoader` | `Bitmap`, `Environment`, `StrictMode`, `KeyEvent`, `Log` | **Rewrite** as `x2me.suite.SuiteLoader` (jar scan + manifest). |
| `javax.microedition.midlet.MIDlet` | `Intent`, `Uri`, `Log` (platformRequest) | **Keep API, replace `platformRequest`** with a port callback. |
| `javax.microedition.util.ContextHolder` | `Context`, `Vibrator`, `Display`, `WindowManager`, `ActivityCompat` | **Replace** with `x2me.port.Native` screen size + vibration stub. |

### 4.2 Rendering (LCDUI) — the largest porting effort

| File | Android dependency | Verdict |
|---|---|---|
| `lcdui.Graphics` | `Bitmap`, `Canvas`, `Paint`, `Path`, `Rect(F)`, `Region`, `Matrix`, `DashPathEffect`, `Color`, `Build`, `Log` | **Rewrite** on a software rasterizer + `Native.fillRect/drawRGB`. Phase 1 does fills, lines, rects, image blits. |
| `lcdui.Canvas` | `GLSurfaceView`, `SurfaceHolder`, `Surface`, `GLES20`, `GLU`, `GLUtils`, `MotionEvent`, `KeyEvent`, `Handler`, `DisplayMetrics` | **Rewrite** as a pure `paint(Graphics)` target; input arrives from the host. |
| `lcdui.graphics.GlesView`, `CanvasView`, `CanvasWrapper`, `ShaderProgram` | GLES20/GLSurfaceView/Bitmap | **Discard** Android view layer; the SDL2 host provides the surface. |
| `lcdui.Image` | `Bitmap`, `BitmapFactory`, `Matrix`, `Rect` | **Rewrite** as `int[]` ARGB; PNG/JPEG decode through the port layer (SDL_image/stb_image). |
| `lcdui.Font` | `Paint`, `Typeface`, `DisplayMetrics`, `TypedValue`, `Color` | **Rewrite** metrics + glyph atlas (phase 2). |
| `lcdui.Displayable`, `Screen`, `Display` | `View`, `LinearLayout`, `TextView`, `AlertDialog`, `LayoutInflater` | **Rewrite** as a headless displayable model (done in phase 1 subset). |
| `lcdui.Alert`, `Form`, `List`, `TextBox`, `TextField(Impl)`, `ChoiceGroup`, `Gauge`, `DateField`, `Spacer`, `StringItem`, `ImageItem`, `CustomItem`, `Item`, `VideoItem` | Widgets: `TextView`, `EditText`, `ListView`, `SeekBar`, `DatePicker`, `ImageView`, `ScrollView`, `PopupWindow`, `Spannable*` | **Rewrite** later as canvas-drawn widgets; API shells are pure. |
| `lcdui.list.*`, `lcdui.commands.*`, `lcdui.overlay.*` | Adapters, soft-key bar, overlay views | **Discard / redraw** on canvas. |
| `lcdui.game.Sprite` | `Matrix` (transform) | **Rewrite** transform math (pure Java). |
| `m3g.Graphics3D` | `Bitmap`, `Rect` | **Rewrite** render target binding to the port layer. |
| `ru.woesss.j2me.micro3d.*` | `Bitmap`, `Canvas`, `PorterDuff`, `GLU`, `GLUtils`, `SparseIntArray`, `Log`, `SharedPreferences` | **Port** to software/GLES2 later; `SparseIntArray` → `HashMap<Integer,Integer>`. |
| `com.mexa.opgl.*`, `com.nokia.mid.m3d.*`, `com.vodafone.util.ImageEncoder` | `Bitmap`, `Matrix`, `GLUtils`, `Rect`, `Build` | **Port** with the image layer. |
| `com.mascotcapsule.micro3d.v3`, `com.motorola.graphics.j3d`, `com.vodafone.v10.graphics.j3d`, `com.motorola.iden.micro3d`, `com.jblend.graphics.j3d` | **none** (pure math) | **Copy directly.** |

### 4.3 Input

| File | Android dependency | Verdict |
|---|---|---|
| `lcdui.keyboard.KeyMapper` | `KeyEvent`, `KeyCharacterMap`, `InputDevice`, `MotionEvent`, `SparseIntArray` | **Rewrite** as `x2me.input.KeyMap` fed by SDL keycodes. |
| `lcdui.keyboard.VirtualKeyboard`, `DelKeyWorkaround`, `RectSnap` | `View`, `HandlerThread`, `PointF`, `RectF`, `SparseBooleanArray` | **Discard** (on-screen keyboard is host UI); `RectSnap` math is reusable. |
| `lcdui.Canvas` (key/motion) | `KeyEvent`, `MotionEvent`, `InputConnection` | **Rewrite** (see 4.2). |
| `com.nokia.mid.ui.Clipboard`, `DirectUtils`, `DirectGraphicsImp`, `SoftNotificationImpl`, `NotificationBroadcastReceiver` | `ClipboardManager`, `Notification*`, `PendingIntent`, `Manifest` | **Port**: clipboard → SDL clipboard; notifications → no-op/stub. |

### 4.4 Audio

| File | Android dependency | Verdict |
|---|---|---|
| `media.Manager`, `MicroPlayer`, `AndroidPlayer`, `BasePlayer`, `InternalDataSource`, `InternalMetaData` | `MediaPlayer`, `MediaMetadataRetriever`, `MimeTypeMap`, `Manifest`, `Log` | **Rewrite** on an SDL2 audio mixer (WAV/MP3/OGG via dr_libs/stb_vorbis). |
| `media.CameraController`, `CameraPlayer` | `androidx.camera.*`, `PreviewView`, `ImageFormat`, `Bitmap` | **Defer / optional.** Not needed for phase 1–2. |
| `media.RecordPlayer` | `MediaRecorder` | **Defer.** |
| `media.tone.*` | `Log` | **Copy** (tone synthesis is pure); route PCM to SDL audio. |
| `ru.woesss.j2me.mmapi.*` | `Log`, `Keep`, `MimeTypeMap` | **Copy + shim** logging/mime lookup. |
| `com.samsung.util.AudioClip`, `com.nokia.mid.sound.Sound`, `com.siemens.mp.media.*`, `com.vodafone.v10.sound.*`, `com.motorola.midi.*`, `com.kddi.media.*` | `Log` (2 files) / none | **Copy** onto the SDL audio backend. |

### 4.5 Persistence, filesystem, network

| File | Android dependency | Verdict |
|---|---|---|
| `rms.RecordStore`, `rms.impl.RecordStoreImpl` | none / `Log` | **Copy.** Swap the storage root for an app-data directory. |
| `rms.impl.AndroidRecordStoreManager` | `Log` | **Rename** `FileRecordStoreManager`, path via port layer. |
| `org.microemu.cldc.file.FileSystemFileConnection` | `Context`, `Uri`, `FileProvider`, `Log` | **Rewrite** on POSIX/Win32 file APIs; drop `content://`. |
| `org.microemu.cldc.{socket,datagram,http,https,ssl,sms,resource}` | none | **Copy.** |
| `org.microemu.cldc.{btspp,btl2cap}`, `javax.bluetooth.*` | `android.bluetooth.*`, `BroadcastReceiver`, `ParcelUuid` | **Replace** with a Bluetooth backend or stub (desktop: no-op). |
| `javax.microedition.location.*` | `LocationManager`, `GpsStatus`, `OnNmeaMessageListener`, `Manifest` | **Stub** on desktop, pluggable provider later. |
| `javax.microedition.sensor.AndroidSensorManager` | `android.hardware.Sensor` | **Stub**; replace with SDL sensor/gamepad where available. |

### 4.6 Launcher UI (discard)

`ru.playsoftware.j2meloader.*` (65 files, 493 imports, 160 distinct symbols):
`MainActivity`, `ConfigActivity`, settings screens, `AppList`, `AppsDatabase`,
crash reporter, file picker, `MicroActivity` integration. None of this belongs
in X2ME; the SDL2 host replaces windowing, the file picker becomes a native
dialog (or CLI argument), and app metadata moves to a small JSON store.

---

## 5. Replacement map (Android API → X2ME)

| Android API family | Runtime imports | Files | X2ME replacement |
|---|---:|---:|---|
| `android.util` (`Log`, `SparseIntArray`, `TypedValue`, `DisplayMetrics`) | 62 | 53 | `x2me.port.Log`, `HashMap`, fixed metrics |
| `android.view` (`View`, `KeyEvent`, `MotionEvent`, `SurfaceView`) | 80 | 36 | SDL2 events → `x2me.port.Native.pollKey` |
| `android.graphics` (`Bitmap`, `Canvas`, `Paint`, `Rect`, `Matrix`) | 71 | 29 | Software rasterizer + `Native.fillRect/drawRGB` |
| `android.content` (`Context`, `Intent`, `SharedPreferences`) | 60 | 41 | Host config / `x2me.port` |
| `android.widget` (22 files), `android.text` (11), `android.app` (5) | 76 | 33 | Canvas-drawn widgets (phase 3) |
| `android.os` (`Bundle`, `Handler`, `Build`, `Environment`) | 33 | 20 | Host loop, compile-time feature flags |
| `androidx.annotation` (`NonNull`, `Nullable`, `Keep`) | 23 | 18 | Remove (or keep as source-only no-ops) |
| `android.opengl` (`GLES20`, `GLU`, `GLUtils`) | 14 | 7 | SDL_Renderer / GLES2 backend |
| `android.bluetooth` | 18 | 9 | Optional BT backend (desktop: stub) |
| `androidx.core` / `appcompat` / `fragment` / `activity` / `lifecycle` | 55 | ~25 | Discard with launcher/shell |
| `androidx.camera` | 12 | 2 | Defer (camera not in scope for phase 1–2) |
| `android.media` | 5 | 5 | SDL audio mixer |
| `android.hardware`, `android.location` | 8 | 4 | Stub / pluggable |
| `android.net` (`Uri`) | 6 | 6 | POSIX paths |
| `android.webkit` (`MimeTypeMap`) | 2 | 2 | Small MIME table |

---

## 6. Classes that are already Android-free (direct-copy candidates)

599 − 116 = **483 runtime files have no Android import**. The high-value ones:

- `javax.microedition.rms` (10), `javax.microedition.io` (24),
  `javax.microedition.pim` (14), `javax.microedition.pki` (2),
  `javax.microedition.amms` (46), `javax.microedition.content` (8),
  `javax.obex` (8), `javax.wireless.messaging` (7/8).
- All vendor 3D math: `com.mascotcapsule.micro3d.v3` (11),
  `com.motorola.graphics.j3d` (11), `com.motorola.iden.micro3d` (18),
  `com.vodafone.v10.graphics.j3d` (11), `com.jblend.graphics.j3d` (10/11).
- Most vendor audio APIs: `com.siemens.mp.media` (7), `com.vodafone.v10.sound`
  (5), `com.kddi.media` (4), `com.jblend.media` (3), `com.motorola.midi` (1).
- `org.microemu.cldc.{socket,datagram,http,https,ssl,sms,resource}` (11).
- `javax.microedition.lcdui.event` (5/7, `Log` only),
  `javax.microedition.lcdui.game` (4/5, one `Matrix` use).

These can be copied verbatim into `java/src/` with their Apache-2.0 headers
intact, then compiled against the X2ME port layer.

---

## 7. Effort assessment

| Subsystem | Effort | Blocking for a playable MIDlet? |
|---|---|---|
| `Graphics`/`Canvas`/`Display`/`Image`/`Font` on SDL2 | High (done partially in phase 1) | **Yes** |
| MIDlet suite loading (`MicroLoader`, descriptor parsing) | Medium | **Yes** |
| Input mapping + virtual keypad | Low | **Yes** |
| RMS + file connections | Low | No (most games save high scores) |
| Audio (MMAPI + tones) | Medium | No, but expected |
| Form/List/TextBox widgets | Medium | No (many games use Canvas only) |
| 3D (M3G / Mascot Capsule) | High | No |
| Bluetooth / location / sensors | Low (stub) | No |
| Camera | Defer | No |

The audit confirms the phase 1 strategy: **do not port the Android view
hierarchy**. Keep the J2ME API signatures, replace the rendering/input/audio
bottoms with a small native port layer, and copy the ~480 Android-free files
as-is.

---

## 7. Phase 4 delta — 3D, pointer input, JSR-75 and GLES2

The Phase 4 port removes the last Android-shaped pieces from the 3D, pointer
and filesystem paths. The only remaining `android.*` import in the portable
Java tree is the deliberate `android.util.Log` shim (`java/src/android/util/Log.java`),
used by two RMS classes; no Android framework class is required at runtime.

| J2ME-Loader subsystem | Android dependency removed | X2ME replacement |
|---|---|---|
| `javax.microedition.m3g.Graphics3D` | `android.graphics.Bitmap`, `android.graphics.Rect` | `Graphics` surface + plain ARGB `int[]`; software triangle rasterizer with z-buffer, near-plane clipping and texture sampling |
| `ru.woesss.j2me.micro3d.*` (Mascot Capsule) | `Bitmap`, `Canvas`, `PorterDuff`, `GLU`, `GLUtils`, `SparseIntArray`, `Log`, `SharedPreferences` | `com.mascotcapsule.micro3d.v3` pure-math port + `MascotRaster` software rasterizer; no Android/GLU calls |
| `lcdui.Canvas` motion handling | `android.view.MotionEvent`, `InputConnection` | `x2me.port.Native` pointer queue; `Display` dispatch to `Canvas.pointerPressed/Released/Dragged`; SDL mouse/touch host bridge |
| `org.microemu.cldc.file.FileSystemFileConnection` | `Context`, `Uri`, `FileProvider` | `javax.microedition.io.file.FileConnectionImpl` over `java.io.File`, rooted at `./data/<suite-id>/`; `file:///` protocol registered in the bootstrap jar |
| `lcdui.graphics.GlesView` / Android GLES20 | `GLSurfaceView`, `GLES20`, `GLU`, `GLUtils` | optional `src/x2me_gl.cpp` GLES2/WebGL1 backend (`NativeGL`) with GLSL ES 1.00 shaders; software rasterizer remains the fallback |

### Verification hooks

- `tests/midlets/phase4` covers M3G, Mascot Capsule, pointer input, JSR-75 and
  the GLES2 shader smoke triangle.
- `tools/verify_phase4.sh` builds the jars, runs all five MIDlets headlessly
  (`SDL_VIDEODRIVER=dummy`, with `offscreen` for the GL context) and asserts on
  logs plus BMP pixel counts.
- `tools/build_jars.sh` adds the JSR-75 protocol, file connection and suite
  support classes to `minijvm_rt.jar`, because `javax.microedition.io.Connector`
  resolves protocol classes through the bootstrap loader.
