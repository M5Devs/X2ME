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

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Hashtable;
import java.util.Vector;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Loads a MIDlet suite from an external jar, optionally merging a JAD. */
public final class SuiteLoader {
	private static final String MANIFEST = "META-INF/MANIFEST.MF";

	private SuiteLoader() {
	}

	public static SuiteInfo load(String jarPath, String jadPath) throws IOException {
		if (jarPath == null || jarPath.length() == 0) {
			throw new IOException("empty jar path");
		}
		ZipFile archive = new ZipFile(jarPath);
		try {
			Hashtable properties = new Hashtable();
			ZipEntry manifest = archive.getEntry(MANIFEST);
			if (manifest != null) {
				InputStream in = archive.getInputStream(manifest);
				try {
					properties.putAll(ManifestParser.parse(in));
				} finally {
					in.close();
				}
			}
			if (jadPath != null && jadPath.length() > 0) {
				InputStream in = new FileInputStream(jadPath);
				try {
					// JAD values win over the manifest, as on real devices.
					properties.putAll(ManifestParser.parse(in));
				} finally {
					in.close();
				}
			}
			if (!properties.containsKey("MIDlet-Name")) {
				properties.put("MIDlet-Name", baseName(jarPath));
			}

			Vector midlets = parseMidlets(properties);
			if (midlets.size() == 0) {
				throw new IOException("no MIDlet-1 entry in " + jarPath);
			}
			return new SuiteInfo(jarPath, jadPath, properties, midlets, archive);
		} catch (IOException e) {
			archive.close();
			throw e;
		} catch (RuntimeException e) {
			archive.close();
			throw e;
		}
	}

	private static Vector parseMidlets(Hashtable properties) {
		Vector midlets = new Vector();
		for (int index = 1; index < 1000; index++) {
			String value = (String) properties.get("MIDlet-" + index);
			if (value == null) {
				break;
			}
			String name = value;
			String icon = "";
			String className = "";
			int first = value.indexOf(',');
			if (first >= 0) {
				name = value.substring(0, first).trim();
				int second = value.indexOf(',', first + 1);
				if (second >= 0) {
					icon = value.substring(first + 1, second).trim();
					className = value.substring(second + 1).trim();
				} else {
					className = value.substring(first + 1).trim();
				}
			}
			if (className.length() == 0) {
				continue;
			}
			midlets.addElement(new MidletInfo(name, icon, className));
		}
		return midlets;
	}

	private static String baseName(String path) {
		int slash = path.lastIndexOf('/');
		if (slash < 0) {
			slash = path.lastIndexOf('\\');
		}
		String name = slash < 0 ? path : path.substring(slash + 1);
		if (name.toLowerCase().endsWith(".jar")) {
			name = name.substring(0, name.length() - 4);
		}
		return name;
	}
}
