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

/** One {@code MIDlet-N} entry from the manifest or JAD. */
public final class MidletInfo {
	public final String name;
	public final String icon;
	public final String className;

	public MidletInfo(String name, String icon, String className) {
		this.name = name;
		this.icon = icon;
		this.className = className;
	}

	public String toString() {
		return name + " (" + className + ")";
	}
}
