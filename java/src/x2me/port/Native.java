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
 * The framebuffer lives in Java (see {@link Screen}); the host only receives
 * finished frames, decodes images and delivers input. Keeping the surface
 * small makes it cheap to re-implement for a new platform.
 */
public final class Native {
	public static final int KEY_EVENT_NONE = 0;
	public static final int KEY_EVENT_DOWN = 1;
	public static final int KEY_EVENT_UP = 2;
	public static final int KEY_EVENT_REPEAT = 3;

	public static final int POINTER_EVENT_DOWN = 1;
	public static final int POINTER_EVENT_UP = 2;
	public static final int POINTER_EVENT_MOVE = 3;

	private Native() {
	}

	public static native int getScreenWidth();

	public static native int getScreenHeight();

	/** Uploads a width*height ARGB frame to the host and presents it. */
	public static native void present(int[] pixels);

	/** Pumps the host event loop; returns 1 when the app should exit. */
	public static native int pumpEvents();

	/**
	 * Returns a packed key event: {@code (type << 24) | (code & 0xFFFFFF)},
	 * or 0 when the queue is empty.
	 */
	public static native int pollKeyEvent();

	/** Packed pointer event: type<<24 | y<<12 | x. */
	public static native int pollPointerEvent();

	/** True when running inside the Emscripten/WebAssembly build. */
	public static native boolean isWeb();

	public static native long getTicks();

	public static native void log(String message);

	public static native void quit();

	public static native void setTitle(String title);

	public static native void vibrate(int milliseconds);

	/**
	 * Decodes PNG/JPEG/GIF/BMP data into {@code {width, height, argb...}},
	 * or returns null when the image cannot be decoded.
	 */
	public static native int[] decodeImage(byte[] data, int offset, int length);
}
