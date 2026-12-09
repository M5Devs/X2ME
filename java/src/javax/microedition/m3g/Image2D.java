/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;


import javax.microedition.lcdui.Image;

public class Image2D extends Object3D {
        public static final int ALPHA = 96;
        public static final int LUMINANCE = 97;
        public static final int LUMINANCE_ALPHA = 98;
        public static final int RGB = 99;
        public static final int RGBA = 100;

        private int format;
        private int width;
        private int height;
        private int[] pixels;
        private boolean mutable;

        public Image2D(int format, Object image) {
                if (image == null) {
                        throw new NullPointerException();
                }
                if (!(image instanceof Image)) {
                        throw new IllegalArgumentException();
                }
                Image source = (Image) image;
                this.format = format;
                this.width = source.getWidth();
                this.height = source.getHeight();
                this.pixels = new int[width * height];
                source.getRGB(pixels, 0, width, 0, 0, width, height);
                this.mutable = false;
        }

        public Image2D(int format, int width, int height, byte[] image) {
                this(format, width, height, image, null);
        }

        public Image2D(int format, int width, int height, byte[] image, byte[] palette) {
                if (width <= 0 || height <= 0) {
                        throw new IllegalArgumentException();
                }
                this.format = format;
                this.width = width;
                this.height = height;
                this.pixels = new int[width * height];
                this.mutable = false;
                if (image != null) {
                        set(0, 0, width, height, image);
                }
        }

        public Image2D(int format, int width, int height) {
                if (width <= 0 || height <= 0) {
                        throw new IllegalArgumentException();
                }
                this.format = format;
                this.width = width;
                this.height = height;
                this.pixels = new int[width * height];
                this.mutable = true;
        }

        public void set(int x, int y, int width, int height, byte[] image) {
                if (image == null) {
                        throw new NullPointerException();
                }
                if (!mutable) {
                        throw new IllegalStateException("image is immutable");
                }
                int bytes = bytesPerPixel(format);
                if (x < 0 || y < 0 || width < 0 || height < 0
                                || x + width > this.width || y + height > this.height
                                || image.length < width * height * bytes) {
                        throw new IllegalArgumentException();
                }
                int p = 0;
                for (int row = 0; row < height; row++) {
                        for (int col = 0; col < width; col++) {
                                pixels[(y + row) * this.width + x + col] = decode(format, image, p);
                                p += bytes;
                        }
                }
        }

        public boolean isMutable() {
                return mutable;
        }

        public int getFormat() {
                return format;
        }

        public int getWidth() {
                return width;
        }

        public int getHeight() {
                return height;
        }

        int[] getPixels() {
                return pixels;
        }

        int sample(int x, int y) {
                if (x < 0 || y < 0 || x >= width || y >= height) {
                        return 0;
                }
                return pixels[y * width + x];
        }

        private static int bytesPerPixel(int format) {
                switch (format) {
                case ALPHA:
                case LUMINANCE:
                        return 1;
                case LUMINANCE_ALPHA:
                        return 2;
                case RGB:
                        return 3;
                case RGBA:
                        return 4;
                default:
                        throw new IllegalArgumentException("bad format: " + format);
                }
        }

        private static int decode(int format, byte[] data, int p) {
                int a = 255;
                int r;
                int g;
                int b;
                switch (format) {
                case ALPHA:
                        a = data[p] & 0xFF;
                        r = g = b = 255;
                        break;
                case LUMINANCE:
                        r = g = b = data[p] & 0xFF;
                        break;
                case LUMINANCE_ALPHA:
                        r = g = b = data[p] & 0xFF;
                        a = data[p + 1] & 0xFF;
                        break;
                case RGB:
                        r = data[p] & 0xFF;
                        g = data[p + 1] & 0xFF;
                        b = data[p + 2] & 0xFF;
                        break;
                case RGBA:
                        r = data[p] & 0xFF;
                        g = data[p + 1] & 0xFF;
                        b = data[p + 2] & 0xFF;
                        a = data[p + 3] & 0xFF;
                        break;
                default:
                        throw new IllegalArgumentException();
                }
                return (a << 24) | (r << 16) | (g << 8) | b;
        }
}
