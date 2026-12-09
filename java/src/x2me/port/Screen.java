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
 * Java-side display surface. All drawing happens here; {@link #present()}
 * hands the finished ARGB buffer to SDL2 once per frame.
 */
public final class Screen {
	private static final int width = Native.getScreenWidth();
	private static final int height = Native.getScreenHeight();
	private static final int[] pixels = new int[width * height];

	private Screen() {
	}

	public static int getWidth() {
		return width;
	}

	public static int getHeight() {
		return height;
	}

	public static int[] getPixels() {
		return pixels;
	}

	public static void present() {
		Native.present(pixels);
	}

	public static void clear(int argb) {
		for (int i = 0; i < pixels.length; i++) {
			pixels[i] = argb;
		}
	}
}
