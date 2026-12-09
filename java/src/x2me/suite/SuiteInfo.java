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
import java.util.Vector;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Parsed MIDlet suite: manifest/JAD properties, MIDlet list and resources. */
public final class SuiteInfo {
	private final String jarPath;
	private final String jadPath;
	private final Hashtable properties;
	private final Vector midlets;
	private final ZipFile archive;

	SuiteInfo(String jarPath, String jadPath, Hashtable properties, Vector midlets, ZipFile archive) {
		this.jarPath = jarPath;
		this.jadPath = jadPath;
		this.properties = properties;
		this.midlets = midlets;
		this.archive = archive;
	}

	public String getJarPath() {
		return jarPath;
	}

	public String getJadPath() {
		return jadPath;
	}

	public Hashtable getProperties() {
		return properties;
	}

	public String getProperty(String key) {
		return (String) properties.get(key);
	}

	public String getName() {
		return getProperty("MIDlet-Name");
	}

	public String getVersion() {
		return getProperty("MIDlet-Version");
	}

	public String getVendor() {
		return getProperty("MIDlet-Vendor");
	}

	public String getIcon() {
		return getProperty("MIDlet-Icon");
	}

	public int getMidletCount() {
		return midlets.size();
	}

	public MidletInfo getMidlet(int index) {
		return (MidletInfo) midlets.elementAt(index);
	}

	public MidletInfo select(String selector) {
		if (selector == null || selector.length() == 0) {
			return getMidlet(0);
		}
		try {
			int index = Integer.parseInt(selector);
			if (index >= 1 && index <= midlets.size()) {
				return getMidlet(index - 1);
			}
		} catch (NumberFormatException ignored) {
			// not an index: fall through to a class/name match
		}
		for (int i = 0; i < midlets.size(); i++) {
			MidletInfo info = getMidlet(i);
			if (selector.equals(info.className) || selector.equals(info.name)) {
				return info;
			}
		}
		throw new IllegalArgumentException("no such MIDlet: " + selector
				+ " (suite has " + midlets.size() + ")");
	}

	/** Reads a jar entry; returns null when it does not exist. */
	public synchronized byte[] readResource(String name) {
		if (name == null) {
			return null;
		}
		String entryName = name;
		while (entryName.startsWith("/")) {
			entryName = entryName.substring(1);
		}
		entryName = entryName.replace('\\', '/');
		ZipEntry entry = archive.getEntry(entryName);
		if (entry == null) {
			return null;
		}
		InputStream in = null;
		try {
			in = archive.getInputStream(entry);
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
			if (in != null) {
				try {
					in.close();
				} catch (IOException ignored) {
				}
			}
		}
	}

	public synchronized void close() {
		try {
			archive.close();
		} catch (IOException ignored) {
		}
	}

	public String toString() {
		return getName() + " " + getVersion() + " by " + getVendor()
				+ " (" + midlets.size() + " MIDlet(s))";
	}
}
