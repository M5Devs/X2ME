/*
 * X2ME - portable Mascot Capsule support.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.mascotcapsule.micro3d.v3;

import java.io.IOException;

import javax.microedition.lcdui.Image;
import x2me.suite.SuiteContext;

public class Texture {
        final boolean isForModel;
        int width;
        int height;
        int[] pixels;

        public Texture(byte[] data, boolean isForModel) {
                this.isForModel = isForModel;
                decode(data);
        }

        public Texture(String name, boolean isForModel) throws IOException {
                this.isForModel = isForModel;
                byte[] data = SuiteContext.readResource(name);
                if (data == null) {
                        throw new IOException("texture not found: " + name);
                }
                decode(data);
        }

        public final void dispose() {
                pixels = null;
        }

        int sample(int x, int y) {
                if (pixels == null || width <= 0 || height <= 0) {
                        return 0xFFFFFFFF;
                }
                if (x < 0 || y < 0 || x >= width || y >= height) {
                        return 0;
                }
                return pixels[y * width + x];
        }

        private void decode(byte[] data) {
                if (data == null) {
                        throw new NullPointerException();
                }
                try {
                        Image image = Image.createImage(data, 0, data.length);
                        width = image.getWidth();
                        height = image.getHeight();
                        pixels = new int[width * height];
                        image.getRGB(pixels, 0, width, 0, 0, width, height);
                } catch (Throwable t) {
                        width = 1;
                        height = 1;
                        pixels = new int[]{0xFFFFFFFF};
                }
        }
}
