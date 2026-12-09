/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package x2me.suite;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Process-wide access to the loaded suite and its per-suite data folders. */
public final class SuiteContext {
	private static SuiteInfo suite;

	private SuiteContext() {
	}

	public static void setSuite(SuiteInfo value) {
		suite = value;
	}

	public static SuiteInfo getSuite() {
		return suite;
	}

	public static String getProperty(String key) {
		return suite == null ? null : suite.getProperty(key);
	}

	/** Stable, filesystem-safe identifier used for RMS/data folders. */
	public static String getSuiteId() {
		String raw = suite == null ? "default" : suite.getName();
		if (raw == null || raw.length() == 0) {
			raw = "suite";
		}
		StringBuffer safe = new StringBuffer();
		for (int i = 0; i < raw.length() && safe.length() < 64; i++) {
			char c = raw.charAt(i);
			if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
					|| (c >= '0' && c <= '9') || c == '-' || c == '_' || c == '.') {
				safe.append(c);
			} else {
				safe.append('_');
			}
		}
		return safe.toString();
	}

	public static String getRmsDir() {
		return "rms/" + getSuiteId();
	}

	public static String getDataDir() {
		return "data/" + getSuiteId();
	}

	/**
	 * Reads a suite resource, falling back to the classpath so built-in test
	 * assets keep working without a suite.
	 */
	public static byte[] readResource(String name) {
		if (suite != null) {
			byte[] data = suite.readResource(name);
			if (data != null) {
				return data;
			}
		}
		String path = name.startsWith("/") ? name : "/" + name;
		InputStream in = SuiteContext.class.getResourceAsStream(path);
		if (in == null) {
			return null;
		}
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[4096];
			int read;
			while ((read = in.read(buffer)) != -1) {
				out.write(buffer, 0, read);
			}
			return out.toByteArray();
		} catch (IOException e) {
			return null;
		} finally {
			try {
				in.close();
			} catch (IOException ignored) {
			}
		}
	}
}
