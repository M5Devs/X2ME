/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package x2me.port;

/**
 * Narrow native bridge between the Java J2ME API layer and the SDL2 host.
 *
 * Every method here is implemented in src/x2me_port.cpp and registered with
 * miniJVM through native_reg_lib(). Keeping the surface small makes it cheap
 * to re-implement for a new platform (desktop, Android, Web/Emscripten).
 */
public final class Native {
	private Native() {
	}

	public static native int getScreenWidth();

	public static native int getScreenHeight();

	public static native void fillRect(int x, int y, int width, int height, int argb);

	public static native void drawLine(int x1, int y1, int x2, int y2, int argb);

	public static native void drawRGB(int[] rgb, int offset, int scanlength,
	                                  int x, int y, int width, int height, boolean processAlpha);

	public static native void present();

	/** Pumps the host event loop; returns 1 when the app should exit. */
	public static native int pumpEvents();

	/** Returns the next pending J2ME key code, or 0 when the queue is empty. */
	public static native int pollKey();

	public static native long getTicks();

	public static native void log(String message);

	public static native void quit();
}
