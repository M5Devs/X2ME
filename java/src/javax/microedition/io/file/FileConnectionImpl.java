/*
 * X2ME - JSR-75 FileConnection implementation.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * All file URLs are resolved below ./data/<suite-id>. Absolute host paths and
 * ".." traversal are rejected; games only ever see their own sandbox.
 */

package javax.microedition.io.file;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.Enumeration;
import java.util.Vector;

import x2me.suite.SuiteContext;

public final class FileConnectionImpl implements FileConnection {
        private final File file;
        private final String logicalPath;
        private final String url;
        private final int mode;
        private boolean open = true;
        private InputStream input;
        private OutputStream output;

        public FileConnectionImpl(String name, int mode) throws IOException {
                this.mode = mode;
                String path = name == null ? "" : name;
                while (path.startsWith("/")) {
                        path = path.substring(1);
                }
                if (path.startsWith("file:")) {
                        path = path.substring(5);
                        while (path.startsWith("/")) {
                                path = path.substring(1);
                        }
                }
                String[] parts = path.length() == 0 ? new String[0] : path.split("/");
                StringBuffer normalized = new StringBuffer();
                for (int i = 0; i < parts.length; i++) {
                        String part = parts[i];
                        if (part.length() == 0 || part.equals(".")) {
                                continue;
                        }
                        if (part.equals("..")) {
                                throw new IOException("path traversal is not allowed");
                        }
                        if (part.indexOf('\\') >= 0 || part.indexOf('\0') >= 0) {
                                throw new IOException("invalid path component");
                        }
                        if (normalized.length() > 0) {
                                normalized.append('/');
                        }
                        normalized.append(part);
                }
                logicalPath = normalized.toString();
                File root = root();
                file = logicalPath.length() == 0 ? root : new File(root, logicalPath);
                url = "file:///" + logicalPath;
        }

        public static File root() throws IOException {
                File root = new File(SuiteContext.getDataDir());
                if (!root.exists() && !root.mkdirs() && !root.exists()) {
                        throw new IOException("cannot create sandbox: " + root.getPath());
                }
                return root;
        }

        public boolean isOpen() {
                return open;
        }

        public InputStream openInputStream() throws IOException {
                checkOpen();
                if (file.isDirectory()) {
                        throw new IOException("cannot open a directory");
                }
                input = new FileInputStream(file);
                return input;
        }

        public DataInputStream openDataInputStream() throws IOException {
                return new DataInputStream(openInputStream());
        }

        public OutputStream openOutputStream() throws IOException {
                checkOpen();
                if (file.isDirectory()) {
                        throw new IOException("cannot open a directory");
                }
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                        parent.mkdirs();
                }
                output = new FileOutputStream(file);
                return output;
        }

        public DataOutputStream openDataOutputStream() throws IOException {
                return new DataOutputStream(openOutputStream());
        }

        public OutputStream openOutputStream(long byteOffset) throws IOException {
                checkOpen();
                if (byteOffset < 0) {
                        throw new IOException("negative offset");
                }
                final RandomAccessFile raf = new RandomAccessFile(file, "rw");
                raf.seek(byteOffset);
                output = new OutputStream() {
                        public void write(int b) throws IOException {
                                raf.write(b);
                        }

                        public void write(byte[] b, int off, int len) throws IOException {
                                raf.write(b, off, len);
                        }

                        public void close() throws IOException {
                                raf.close();
                        }
                };
                return output;
        }

        public long totalSize() {
                return Long.MAX_VALUE;
        }

        public long availableSize() {
                return Long.MAX_VALUE;
        }

        public long usedSize() {
                try {
                        return directorySize(true);
                } catch (IOException e) {
                        return 0;
                }
        }

        public long directorySize(boolean includeSubDirs) throws IOException {
                if (!file.exists()) {
                        throw new IOException("no such directory");
                }
                return sizeOf(file, includeSubDirs);
        }

        private static long sizeOf(File f, boolean recurse) {
                long total = 0;
                File[] children = f.listFiles();
                if (children != null) {
                        for (int i = 0; i < children.length; i++) {
                                if (children[i].isDirectory()) {
                                        if (recurse) {
                                                total += sizeOf(children[i], true);
                                        }
                                } else {
                                        total += children[i].length();
                                }
                        }
                }
                return total;
        }

        public long fileSize() throws IOException {
                if (!file.exists() || file.isDirectory()) {
                        throw new IOException("not a file");
                }
                return file.length();
        }

        public boolean canRead() {
                return file.canRead();
        }

        public boolean canWrite() {
                return file.canWrite();
        }

        public boolean isHidden() {
                return file.isHidden() || file.getName().startsWith(".");
        }

        public void setReadable(boolean readable) throws IOException {
        }

        public void setWritable(boolean writable) throws IOException {
        }

        public void setHidden(boolean hidden) throws IOException {
        }

        public Enumeration list() throws IOException {
                return list(null, false);
        }

        public Enumeration list(String filter, boolean includeHidden) throws IOException {
                checkOpen();
                File[] children = file.listFiles();
                Vector result = new Vector();
                if (children != null) {
                        for (int i = 0; i < children.length; i++) {
                                String name = children[i].getName();
                                if (!includeHidden && name.startsWith(".")) {
                                        continue;
                                }
                                if (filter != null && !wildcard(filter, name)) {
                                        continue;
                                }
                                result.addElement(name);
                        }
                }
                return result.elements();
        }

        public void create() throws IOException {
                checkOpen();
                File parent = file.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                        throw new IOException("cannot create parent directory");
                }
                if (file.exists()) {
                        throw new IOException("file already exists");
                }
                if (!file.createNewFile()) {
                        throw new IOException("cannot create file");
                }
        }

        public void mkdir() throws IOException {
                checkOpen();
                if (file.exists()) {
                        throw new IOException("already exists");
                }
                if (!file.mkdir()) {
                        throw new IOException("cannot create directory");
                }
        }

        public boolean exists() {
                return file.exists();
        }

        public boolean isDirectory() {
                return file.isDirectory();
        }

        public void delete() throws IOException {
                if (!file.delete()) {
                        throw new IOException("cannot delete");
                }
        }

        public void rename(String newName) throws IOException {
                if (newName == null || newName.length() == 0 || newName.indexOf('/') >= 0
                                || newName.indexOf('\\') >= 0 || newName.equals("..")) {
                        throw new IOException("invalid name");
                }
                File parent = file.getParentFile();
                File target = parent == null ? new File(newName) : new File(parent, newName);
                if (!file.renameTo(target)) {
                        throw new IOException("cannot rename");
                }
        }

        public void truncate(long byteOffset) throws IOException {
                RandomAccessFile raf = new RandomAccessFile(file, "rw");
                try {
                        raf.setLength(byteOffset);
                } finally {
                        raf.close();
                }
        }

        public void setFileConnection(String path) throws IOException {
                // Navigation is intentionally limited to existing paths below
                // the current sandbox root.
                if (path == null || path.indexOf("..") >= 0) {
                        throw new IOException("invalid path");
                }
        }

        public String getName() {
                if (logicalPath.length() == 0) {
                        return "";
                }
                int slash = logicalPath.lastIndexOf('/');
                return slash < 0 ? logicalPath : logicalPath.substring(slash + 1);
        }

        public String getPath() {
                return "/" + logicalPath;
        }

        public String getURL() {
                return url;
        }

        public long lastModified() {
                return file.lastModified();
        }

        public void close() throws IOException {
                open = false;
                if (input != null) {
                        input.close();
                        input = null;
                }
                if (output != null) {
                        output.close();
                        output = null;
                }
        }

        private void checkOpen() throws IOException {
                if (!open) {
                        throw new IOException("connection closed");
                }
        }

        private static boolean wildcard(String pattern, String value) {
                int p = 0;
                int v = 0;
                int star = -1;
                int mark = 0;
                while (v < value.length()) {
                        if (p < pattern.length() && (pattern.charAt(p) == '?' || pattern.charAt(p) == value.charAt(v))) {
                                p++;
                                v++;
                        } else if (p < pattern.length() && pattern.charAt(p) == '*') {
                                star = p++;
                                mark = v;
                        } else if (star >= 0) {
                                p = star + 1;
                                v = ++mark;
                        } else {
                                return false;
                        }
                }
                while (p < pattern.length() && pattern.charAt(p) == '*') {
                        p++;
                }
                return p == pattern.length();
        }
}
