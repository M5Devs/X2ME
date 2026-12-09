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

import javax.microedition.lcdui.Display;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;

/**
 * PoC entry point. The host calls main(); this class owns the frame loop so
 * that input dispatch and painting stay on one thread, which matches the
 * single-threaded miniJVM embedding model used in phase 1.
 */
public final class Launcher {
	private static final int FRAME_DELAY_MS = 16;

	private Launcher() {
	}

	public static void main(String[] args) throws Exception {
		String midletClass = args.length > 0 ? args[0] : "com.example.poc.PocMidlet";
		Native.log("X2ME: launching " + midletClass);

		MIDlet midlet = (MIDlet) Class.forName(midletClass).newInstance();
		midlet.startApp();

		Display display = Display.getDisplay(midlet);
		long frames = 0;
		while (Native.pumpEvents() == 0) {
			int key;
			while ((key = Native.pollKey()) != 0) {
				display.dispatchKey(key);
			}
			display.repaint();
			Native.present();
			frames++;
			if (display.isQuitRequested()) {
				break;
			}
			Thread.sleep(FRAME_DELAY_MS);
		}

		Native.log("X2ME: frame loop finished after " + frames + " frames");
		midlet.destroyApp(true);
		Native.quit();
	}
}
