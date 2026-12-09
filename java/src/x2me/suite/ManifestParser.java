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
import java.util.Hashtable;

/**
 * Parses JAR manifests and JAD descriptors. Both use the same line format:
 * {@code Key: Value}, with continuation lines starting with a single space.
 */
public final class ManifestParser {
	private ManifestParser() {
	}

	public static Hashtable parse(InputStream stream) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buffer = new byte[4096];
		int read;
		while ((read = stream.read(buffer)) != -1) {
			out.write(buffer, 0, read);
		}
		byte[] bytes = out.toByteArray();
		return parse(new String(bytes, 0, bytes.length));
	}

	public static Hashtable parse(String text) {
		Hashtable properties = new Hashtable();
		String lastKey = null;
		int pos = 0;
		while (pos <= text.length()) {
			int end = text.indexOf('\n', pos);
			if (end < 0) {
				end = text.length();
			}
			String line = text.substring(pos, end);
			pos = end + 1;
			if (line.endsWith("\r")) {
				line = line.substring(0, line.length() - 1);
			}
			if (line.length() == 0) {
				lastKey = null;
				continue;
			}
			if (line.charAt(0) == ' ' || line.charAt(0) == '\t') {
				if (lastKey != null) {
					String previous = (String) properties.get(lastKey);
					properties.put(lastKey, previous + line.substring(1));
				}
				continue;
			}
			int colon = line.indexOf(':');
			if (colon <= 0) {
				continue;
			}
			String key = line.substring(0, colon).trim();
			String value = line.substring(colon + 1).trim();
			properties.put(key, value);
			lastKey = key;
		}
		return properties;
	}
}
