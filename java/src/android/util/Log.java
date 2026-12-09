/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 *
 * Compatibility shim for copied J2ME-Loader code. Android log output is
 * routed to stdout with a compact tag so headless runs stay readable.
 */

package android.util;

public final class Log {
	public static final int VERBOSE = 2;
	public static final int DEBUG = 3;
	public static final int INFO = 4;
	public static final int WARN = 5;
	public static final int ERROR = 6;

	private Log() {
	}

	public static int v(String tag, String msg) {
		return println("V", tag, msg);
	}

	public static int d(String tag, String msg) {
		return println("D", tag, msg);
	}

	public static int i(String tag, String msg) {
		return println("I", tag, msg);
	}

	public static int w(String tag, String msg) {
		return println("W", tag, msg);
	}

	public static int e(String tag, String msg) {
		return println("E", tag, msg);
	}

	public static int v(String tag, String msg, Throwable tr) {
		return println("V", tag, msg + ": " + tr);
	}

	public static int d(String tag, String msg, Throwable tr) {
		return println("D", tag, msg + ": " + tr);
	}

	public static int i(String tag, String msg, Throwable tr) {
		return println("I", tag, msg + ": " + tr);
	}

	public static int w(String tag, String msg, Throwable tr) {
		return println("W", tag, msg + ": " + tr);
	}

	public static int e(String tag, String msg, Throwable tr) {
		return println("E", tag, msg + ": " + tr);
	}

	private static int println(String level, String tag, String msg) {
		System.out.println("[" + level + "/" + tag + "] " + msg);
		return 0;
	}
}
