/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package x2me;

import java.util.Hashtable;

import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;
import x2me.suite.MidletInfo;
import x2me.suite.SuiteContext;
import x2me.suite.SuiteInfo;
import x2me.suite.SuiteLoader;

/**
 * Entry point called by the native host. Arguments: suite jar, jad, MIDlet
 * selector, fps. An empty jar runs the built-in PoC MIDlet.
 *
 * Desktop hosts call {@link #main(String[])} and block in the loop. The
 * Emscripten host calls {@link #start(String[])} once, then {@link #frame()}
 * from emscripten_set_main_loop; this keeps the browser event loop responsive.
 */
public final class Launcher {
        private static SuiteInfo activeSuite;
        private static MIDlet activeMidlet;
        private static Display activeDisplay;
        private static final int MAX_FRAME_FAILURES = 600;
        private static int frameFailures = 0;
        private static int activeFps = 60;

        private Launcher() {
        }

        public static void main(String[] args) throws Exception {
                try {
                        start(args);
                } catch (Throwable t) {
                        logThrowable("Launcher.start", t);
                        throw t;
                }
                if (Native.isWeb()) {
                        // The browser drives frame()/stop() through its own loop.
                        return;
                }
                try {
                        runLoop(activeDisplay, activeFps);
                } catch (Throwable t) {
                        logThrowable("Launcher.main", t);
                        throw t;
                } finally {
                        stop();
                }
        }

        public static void start(String[] args) throws Exception {
                stop();
                String jarPath = arg(args, 0);
                String jadPath = arg(args, 1);
                String selector = arg(args, 2);
                int fps = parseInt(arg(args, 3), 60);
                setSystemDefault("microedition.configuration", "CLDC-1.1");
                setSystemDefault("microedition.profiles", "MIDP-2.0");
                setSystemDefault("microedition.platform", "X2ME");
                setSystemDefault("microedition.encoding", "UTF-8");
                setSystemDefault("microedition.locale", "en-US");
                setSystemDefault("microedition.media.version", "1.1");
                setSystemDefault("microedition.io.file.FileConnection.version", "1.0");

                SuiteInfo suite = null;
                MIDlet midlet;
                if (jarPath.length() > 0) {
                        suite = SuiteLoader.load(jarPath, jadPath);
                        SuiteContext.setSuite(suite);
                        Hashtable properties = suite.getProperties();
                        putDefault(properties, "microedition.configuration", "CLDC-1.1");
                        putDefault(properties, "microedition.profiles", "MIDP-2.0");
                        putDefault(properties, "microedition.platform", "X2ME");
                        putDefault(properties, "microedition.encoding", "UTF-8");
                        putDefault(properties, "microedition.locale", "en-US");
                        putDefault(properties, "microedition.media.version", "1.1");
                        putDefault(properties, "microedition.io.file.FileConnection.version", "1.0");
                        MIDlet.initProps(properties);

                        MidletInfo info = suite.select(selector);
                        Native.log("suite: " + suite.getName() + " " + suite.getVersion()
                                        + " by " + suite.getVendor());
                        Native.log("MIDlet-" + (suite.getMidletCount()) + " entries, running "
                                        + info.name + " -> " + info.className);
                        Native.setTitle("X2ME - " + suite.getName());
                        midlet = (MIDlet) Class.forName(info.className).newInstance();
                } else {
                        SuiteContext.setSuite(null);
                        midlet = new com.example.poc.PocMidlet();
                }

                Display display = Display.getDisplay(midlet);
                midlet.startApp();
                if (display.getCurrent() == null) {
                        throw new IllegalStateException("MIDlet did not set a Displayable in startApp()");
                }
                activeSuite = suite;
                activeMidlet = midlet;
                activeDisplay = display;
                activeFps = fps;
        }

        /** One browser frame: drain SDL input, tick timers, paint once, present. */
        public static void frame() {
                Display display = activeDisplay;
                if (display == null) {
                        return;
                }
                try {
                        if (Native.pumpEvents() != 0 || display.isQuitRequested()) {
                                stop();
                                Native.quit();
                                return;
                        }
                        drainInput(display);
                        display.tick();
                        display.paintFrame();
                } catch (Throwable t) {
                        // A game exception must not tear the emulator down; the
                        // browser keeps presenting whatever the last good frame was.
                        logThrowable("Launcher.frame", t);
                        if (++frameFailures > MAX_FRAME_FAILURES) {
                                stop();
                                Native.quit();
                        }
                }
        }

        public static void stop() {
                MIDlet midlet = activeMidlet;
                SuiteInfo suite = activeSuite;
                activeDisplay = null;
                activeMidlet = null;
                activeSuite = null;
                activeFps = 60;
                if (midlet != null) {
                        try {
                                midlet.destroyApp(true);
                        } catch (Throwable t) {
                                logThrowable("destroyApp", t);
                        }
                }
                if (suite != null) {
                        suite.close();
                }
        }

        private static void runLoop(Display display, int fps) {
                long frameMillis = Math.max(1, 1000 / Math.max(1, fps));
                long next = Native.getTicks();
                int failures = 0;
                while (Native.pumpEvents() == 0 && !display.isQuitRequested()) {
                        try {
                                drainInput(display);
                                display.tick();
                                display.paintFrame();
                                failures = 0;
                        } catch (Throwable t) {
                                logThrowable("Launcher.runLoop", t);
                                if (++failures > MAX_FRAME_FAILURES) {
                                        return;
                                }
                        }
                        next += frameMillis;
                        long now = Native.getTicks();
                        if (next > now) {
                                try {
                                        Thread.sleep(next - now);
                                } catch (InterruptedException ignored) {
                                }
                        } else {
                                next = now;
                        }
                }
        }

        private static void drainInput(Display display) {
                int packed;
                while ((packed = Native.pollKeyEvent()) != 0) {
                        int type = (packed >>> 24) & 0xFF;
                        int code = packed & 0xFFFFFF;
                        if (code >= 0x800000) {
                                code -= 0x1000000;
                        }
                        display.dispatchKeyEvent(type, code);
                }
                while ((packed = Native.pollPointerEvent()) != 0) {
                        int type = (packed >>> 24) & 0xFF;
                        int x = packed & 0xFFF;
                        int y = (packed >>> 12) & 0xFFF;
                        display.dispatchPointerEvent(type, x, y);
                }
        }

        private static void setSystemDefault(String key, String value) {
                try {
                        if (System.getProperty(key) == null) {
                                System.setProperty(key, value);
                        }
                } catch (Throwable ignored) {
                }
        }

        private static void putDefault(Hashtable properties, String key, String value) {
                if (!properties.containsKey(key)) {
                        properties.put(key, value);
                }
        }

        private static String arg(String[] args, int index) {
                return args != null && index < args.length && args[index] != null ? args[index] : "";
        }

        private static int parseInt(String value, int fallback) {
                try {
                        return Integer.parseInt(value);
                } catch (NumberFormatException e) {
                        return fallback;
                }
        }

        static void logThrowable(String context, Throwable t) {
                Log.throwable(context, t);
        }
}
