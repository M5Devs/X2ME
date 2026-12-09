/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package com.example.poc;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;
import javax.microedition.midlet.MIDletStateChangeException;

import x2me.port.Native;

/**
 * Phase 1 smoke test: proves the Java API layer reaches the SDL2 framebuffer
 * through the native bridge. Draws colour bars, a border and a moving square
 * whose position is driven by the host clock.
 */
public class PocMidlet extends MIDlet {
	private final PocCanvas canvas = new PocCanvas();

	@Override
	public void startApp() throws MIDletStateChangeException {
		Native.log("PocMidlet.startApp");
		Display.getDisplay(this).setCurrent(canvas);
	}

	@Override
	public void pauseApp() {
	}

	@Override
	public void destroyApp(boolean unconditional) throws MIDletStateChangeException {
		Native.log("PocMidlet.destroyApp");
	}

	private static final class PocCanvas extends Canvas {
		private static final int[] BARS = {
				0xFF202020, 0xFF7F7F7F, 0xFF0000FF, 0xFF00FF00,
				0xFFFFFF00, 0xFFFF0000, 0xFF00FFFF, 0xFFFF00FF
		};

		private int lastKey = -1;

		@Override
		protected void paint(Graphics g) {
			int w = getWidth();
			int h = getHeight();

			int barWidth = (w + BARS.length - 1) / BARS.length;
			for (int i = 0; i < BARS.length; i++) {
				g.setColor(BARS[i]);
				g.fillRect(i * barWidth, 0, barWidth, h / 2);
			}

			g.setColor(0x000000);
			g.fillRect(0, h / 2, w, h / 2);

			g.setColor(0xFFFFFF);
			g.drawRect(0, 0, w, h);

			long t = Native.getTicks();
			int size = 24;
			int travel = Math.max(1, w - size);
			int x = (int) ((t / 4) % travel);
			int y = h / 2 + (h / 4) - size / 2;
			g.setColor(0xFF8000);
			g.fillRect(x, y, size, size);

			if (lastKey != -1) {
				g.setColor(0x00FF00);
				g.fillRect(2, h - 8, 6, 6);
			}
		}

		@Override
		protected void keyPressed(int keyCode) {
			lastKey = keyCode;
			Native.log("PocCanvas keyPressed " + getKeyName(keyCode));
			if (keyCode == KEY_SOFT_RIGHT) {
				notifyDestroyedRequest();
			}
		}

		private void notifyDestroyedRequest() {
			Display.getDisplay(null).requestQuit();
		}
	}
}
