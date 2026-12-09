/*
 * Nokia API for MicroEmulator
 * Copyright (C) 2003 Markus Heberling <markus@heberling.net>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * MODIFIED FOR X2ME: software rasterizer backend (no Android Canvas/Bitmap).
 */

package com.nokia.mid.ui;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

public class DirectGraphicsImp implements DirectGraphics {
        private final Graphics graphics;
        private int argb = 0xFF000000;

        public DirectGraphicsImp(Graphics graphics) {
                this.graphics = graphics;
        }

        public void drawImage(Image image, int x, int y, int anchor, int manipulation) {
                if (image == null) {
                        return;
                }
                if (manipulation == 0) {
                        graphics.drawImage(image, x, y, anchor);
                        return;
                }
                Image rotated = Image.createImage(image, 0, 0, image.getWidth(), image.getHeight(),
                                toTransform(manipulation));
                graphics.drawImage(rotated, x, y, anchor);
        }

        private static int toTransform(int manipulation) {
                if (manipulation == ROTATE_90) {
                        return Graphics.TRANS_ROT90;
                }
                if (manipulation == ROTATE_180) {
                        return Graphics.TRANS_ROT180;
                }
                if (manipulation == ROTATE_270) {
                        return Graphics.TRANS_ROT270;
                }
                if (manipulation == FLIP_HORIZONTAL) {
                        return Graphics.TRANS_MIRROR;
                }
                if (manipulation == FLIP_VERTICAL) {
                        return Graphics.TRANS_MIRROR_ROT180;
                }
                if (manipulation == (ROTATE_90 | FLIP_HORIZONTAL)) {
                        return Graphics.TRANS_MIRROR_ROT90;
                }
                if (manipulation == (ROTATE_270 | FLIP_HORIZONTAL)) {
                        return Graphics.TRANS_MIRROR_ROT270;
                }
                return Graphics.TRANS_NONE;
        }

        public void drawPixels(int[] pixels, boolean transparency, int offset, int scanlength,
                               int x, int y, int width, int height, int manipulation, int format) {
                if (pixels == null || width <= 0 || height <= 0) {
                        return;
                }
                int[] argbPixels;
                if (format == TYPE_INT_8888_ARGB) {
                        argbPixels = pixels;
                } else {
                        argbPixels = new int[width * height];
                        for (int row = 0; row < height; row++) {
                                for (int col = 0; col < width; col++) {
                                        int value = pixels[offset + row * scanlength + col];
                                        if (format == TYPE_INT_888_RGB) {
                                                value |= 0xFF000000;
                                        }
                                        argbPixels[row * width + col] = value;
                                }
                        }
                        offset = 0;
                        scanlength = width;
                }
                if (manipulation == 0) {
                        graphics.drawRGB(argbPixels, offset, scanlength, x, y, width, height, transparency);
                } else {
                        Image image = Image.createRGBImage(argbPixels, width, height, transparency);
                        drawImage(image, x, y, Graphics.LEFT | Graphics.TOP, manipulation);
                }
        }

        public void drawPixels(short[] pixels, boolean transparency, int offset, int scanlength,
                               int x, int y, int width, int height, int manipulation, int format) {
                if (pixels == null) {
                        return;
                }
                int[] argbPixels = new int[width * height];
                for (int row = 0; row < height; row++) {
                        for (int col = 0; col < width; col++) {
                                int value = pixels[offset + row * scanlength + col] & 0xFFFF;
                                if (format == TYPE_USHORT_565_RGB) {
                                        int r = (value >> 11) & 0x1F;
                                        int g = (value >> 5) & 0x3F;
                                        int b = value & 0x1F;
                                        argbPixels[row * width + col] = 0xFF000000
                                                        | (r << 19) | (g << 10) | (b << 3);
                                } else if (format == TYPE_USHORT_4444_ARGB) {
                                        int a = (value >> 12) & 0xF;
                                        int r = (value >> 8) & 0xF;
                                        int g = (value >> 4) & 0xF;
                                        int b = value & 0xF;
                                        argbPixels[row * width + col] = (a * 17 << 24)
                                                        | (r * 17 << 16) | (g * 17 << 8) | (b * 17);
                                } else if (format == TYPE_USHORT_1555_ARGB) {
                                        int a = (value >> 15) & 0x1;
                                        int r = (value >> 10) & 0x1F;
                                        int g = (value >> 5) & 0x1F;
                                        int b = value & 0x1F;
                                        argbPixels[row * width + col] = (a == 0 ? 0 : 0xFF000000)
                                                        | (r << 19) | (g << 11) | (b << 3);
                                } else {
                                        int r = (value >> 8) & 0xF;
                                        int g = (value >> 4) & 0xF;
                                        int b = value & 0xF;
                                        argbPixels[row * width + col] = 0xFF000000
                                                        | (r * 17 << 16) | (g * 17 << 8) | (b * 17);
                                }
                        }
                }
                drawPixels(argbPixels, transparency, 0, width, x, y, width, height, manipulation,
                                TYPE_INT_8888_ARGB);
        }

        public void drawPixels(byte[] pixels, byte[] transparencyMask, int offset, int scanlength,
                               int x, int y, int width, int height, int manipulation, int format) {
                if (pixels == null) {
                        return;
                }
                int[] argbPixels = new int[width * height];
                for (int row = 0; row < height; row++) {
                        for (int col = 0; col < width; col++) {
                                int value = pixels[offset + row * scanlength + col] & 0xFF;
                                if (format == TYPE_BYTE_332_RGB) {
                                        int r = (value >> 5) & 0x7;
                                        int g = (value >> 2) & 0x7;
                                        int b = value & 0x3;
                                        argbPixels[row * width + col] = 0xFF000000
                                                        | (r * 36 << 16) | (g * 36 << 8) | (b * 85);
                                } else {
                                        argbPixels[row * width + col] = 0xFF000000
                                                        | (value << 16) | (value << 8) | value;
                                }
                        }
                }
                drawPixels(argbPixels, false, 0, width, x, y, width, height, manipulation,
                                TYPE_INT_8888_ARGB);
        }

        public void drawPolygon(int[] xPoints, int xOffset, int[] yPoints, int yOffset,
                                int nPoints, int argbColor) {
                if (nPoints < 2) {
                        return;
                }
                graphics.setColor(argbColor & 0xFFFFFF);
                for (int i = 0; i < nPoints; i++) {
                        int next = (i + 1) % nPoints;
                        graphics.drawLine(xPoints[xOffset + i], yPoints[yOffset + i],
                                        xPoints[xOffset + next], yPoints[yOffset + next]);
                }
        }

        public void drawTriangle(int x1, int y1, int x2, int y2, int x3, int y3, int argbColor) {
                graphics.setColor(argbColor & 0xFFFFFF);
                graphics.drawLine(x1, y1, x2, y2);
                graphics.drawLine(x2, y2, x3, y3);
                graphics.drawLine(x3, y3, x1, y1);
        }

        public void fillPolygon(int[] xPoints, int xOffset, int[] yPoints, int yOffset,
                                int nPoints, int argbColor) {
                if (nPoints < 3) {
                        return;
                }
                graphics.setColor(argbColor & 0xFFFFFF);
                int minY = yPoints[yOffset];
                int maxY = minY;
                for (int i = 1; i < nPoints; i++) {
                        minY = Math.min(minY, yPoints[yOffset + i]);
                        maxY = Math.max(maxY, yPoints[yOffset + i]);
                }
                int[] nodes = new int[nPoints];
                for (int y = minY; y <= maxY; y++) {
                        int count = 0;
                        for (int i = 0; i < nPoints; i++) {
                                int j = (i + 1) % nPoints;
                                int y1 = yPoints[yOffset + i];
                                int y2 = yPoints[yOffset + j];
                                if ((y1 <= y && y2 > y) || (y2 <= y && y1 > y)) {
                                        int x1 = xPoints[xOffset + i];
                                        int x2 = xPoints[xOffset + j];
                                        nodes[count++] = x1 + (y - y1) * (x2 - x1) / (y2 - y1);
                                }
                        }
                        for (int i = 0; i < count - 1; i++) {
                                for (int j = 0; j < count - 1 - i; j++) {
                                        if (nodes[j] > nodes[j + 1]) {
                                                int tmp = nodes[j];
                                                nodes[j] = nodes[j + 1];
                                                nodes[j + 1] = tmp;
                                        }
                                }
                        }
                        for (int i = 0; i + 1 < count; i += 2) {
                                graphics.drawLine(nodes[i], y, nodes[i + 1], y);
                        }
                }
        }

        public void fillTriangle(int x1, int y1, int x2, int y2, int x3, int y3, int argbColor) {
                graphics.setColor(argbColor & 0xFFFFFF);
                graphics.fillTriangle(x1, y1, x2, y2, x3, y3);
        }

        public int getAlphaComponent() {
                return (argb >>> 24) & 0xFF;
        }

        public int getNativePixelFormat() {
                return TYPE_INT_8888_ARGB;
        }

        public void getPixels(int[] pixels, int offset, int scanlength, int x, int y,
                              int width, int height, int format) {
                graphics.getPixels(pixels, offset, scanlength, x, y, width, height);
        }

        public void getPixels(short[] pixels, int offset, int scanlength, int x, int y,
                              int width, int height, int format) {
                int[] tmp = new int[width * height];
                graphics.getPixels(tmp, 0, width, x, y, width, height);
                for (int i = 0; i < tmp.length; i++) {
                        int value = tmp[i];
                        int r = (value >> 16) & 0xFF;
                        int g = (value >> 8) & 0xFF;
                        int b = value & 0xFF;
                        if (format == TYPE_USHORT_565_RGB) {
                                pixels[offset + (i / width) * scanlength + (i % width)] =
                                                (short) (((r >> 3) << 11) | ((g >> 2) << 5) | (b >> 3));
                        } else {
                                pixels[offset + (i / width) * scanlength + (i % width)] =
                                                (short) (((r >> 4) << 8) | ((g >> 4) << 4) | (b >> 4));
                        }
                }
        }

        public void getPixels(byte[] pixels, byte[] transparencyMask, int offset, int scanlength,
                              int x, int y, int width, int height, int format) {
                int[] tmp = new int[width * height];
                graphics.getPixels(tmp, 0, width, x, y, width, height);
                for (int i = 0; i < tmp.length; i++) {
                        int value = tmp[i];
                        int gray = (((value >> 16) & 0xFF) + ((value >> 8) & 0xFF) + (value & 0xFF)) / 3;
                        pixels[offset + (i / width) * scanlength + (i % width)] = (byte) gray;
                }
        }

        public void setARGBColor(int argbColor) {
                argb = argbColor;
                graphics.setColor(argbColor & 0xFFFFFF);
        }
}
