/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.microedition.io.Connector;
import javax.microedition.lcdui.Image;

/**
 * Portable M3G resource loader. PNG/JPEG images are decoded through the
 * ordinary LCDUI image path; binary .m3g files are rejected with a clear
 * IOException instead of crashing the VM.
 */
public class Loader {
        private Loader() {
        }

        public static Object3D[] load(String name) throws IOException {
                if (name == null) {
                        throw new NullPointerException();
                }
                if (name.toLowerCase().endsWith(".png") || name.toLowerCase().endsWith(".jpg")
                                || name.toLowerCase().endsWith(".jpeg")
                                || name.toLowerCase().endsWith(".gif")
                                || name.toLowerCase().endsWith(".bmp")) {
                        Image image = Image.createImage(name);
                        return new Object3D[]{new Image2D(Image2D.RGBA, image)};
                }
                InputStream in;
                try {
                        in = Connector.openInputStream(name);
                } catch (Throwable t) {
                        throw new IOException("cannot open M3G resource: " + name);
                }
                try {
                        return load(readAll(in), 0);
                } finally {
                        try {
                                in.close();
                        } catch (IOException ignored) {
                        }
                }
        }

        public static Object3D[] load(byte[] data, int offset) throws IOException {
                if (data == null) {
                        throw new NullPointerException();
                }
                if (offset < 0 || offset >= data.length) {
                        throw new IndexOutOfBoundsException();
                }
                if (data.length - offset >= 8
                                && (data[offset] & 0xFF) == 0x89
                                && data[offset + 1] == 'P'
                                && data[offset + 2] == 'N'
                                && data[offset + 3] == 'G') {
                        Image image = Image.createImage(data, offset, data.length - offset);
                        return new Object3D[]{new Image2D(Image2D.RGBA, image)};
                }
                throw new IOException("binary .m3g loading is not available in the portable renderer");
        }

        private static byte[] readAll(InputStream in) throws IOException {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int read;
                while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                }
                return out.toByteArray();
        }
}
