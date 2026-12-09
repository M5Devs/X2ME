/*
 * X2ME - JSR-75 file system registry.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.io.file;

import java.util.Enumeration;
import java.util.Vector;

public class FileSystemRegistry {
        private static final Vector listeners = new Vector();
        private static final Vector roots = new Vector();

        static {
                roots.addElement("file:///");
        }

        private FileSystemRegistry() {
        }

        public static boolean addFileSystemListener(FileSystemListener listener) {
                if (listener == null) {
                        throw new NullPointerException();
                }
                if (listeners.contains(listener)) {
                        return false;
                }
                listeners.addElement(listener);
                return true;
        }

        public static boolean removeFileSystemListener(FileSystemListener listener) {
                return listeners.removeElement(listener);
        }

        public static Enumeration listRoots() {
                return roots.elements();
        }
}
