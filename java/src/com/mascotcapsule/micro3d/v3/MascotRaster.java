/*
 * X2ME - portable Mascot Capsule rasterizer.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.mascotcapsule.micro3d.v3;

import javax.microedition.lcdui.Graphics;

final class MascotRaster {
        final int width;
        final int height;
        final int[] color;
        final float[] depth;

        MascotRaster(int width, int height) {
                this.width = width;
                this.height = height;
                this.color = new int[width * height];
                this.depth = new float[width * height];
                for (int i = 0; i < depth.length; i++) {
                        depth[i] = Float.POSITIVE_INFINITY;
                }
        }

        void present(Graphics graphics) {
                if (graphics == null) {
                        return;
                }
                graphics.drawRGB(color, 0, width, 0, 0, width, height, true);
        }

        void triangle(int x0, int y0, int z0, float u0, float v0, int c0,
                      int x1, int y1, int z1, float u1, float v1, int c1,
                      int x2, int y2, int z2, float u2, float v2, int c2,
                      Texture texture) {
                int minX = Math.max(0, Math.min(x0, Math.min(x1, x2)));
                int maxX = Math.min(width - 1, Math.max(x0, Math.max(x1, x2)));
                int minY = Math.max(0, Math.min(y0, Math.min(y1, y2)));
                int maxY = Math.min(height - 1, Math.max(y0, Math.max(y1, y2)));
                float area = (x1 - x0) * (y2 - y0) - (y1 - y0) * (x2 - x0);
                if (area == 0f) {
                        return;
                }
                for (int y = minY; y <= maxY; y++) {
                        for (int x = minX; x <= maxX; x++) {
                                float w0 = ((x1 - x) * (y2 - y) - (y1 - y) * (x2 - x)) / area;
                                float w1 = ((x2 - x) * (y0 - y) - (y2 - y) * (x0 - x)) / area;
                                float w2 = 1f - w0 - w1;
                                if (w0 < 0f || w1 < 0f || w2 < 0f) {
                                        continue;
                                }
                                float z = w0 * z0 + w1 * z1 + w2 * z2;
                                int index = y * width + x;
                                if (z >= depth[index]) {
                                        continue;
                                }
                                int c = blendColor(c0, c1, c2, w0, w1, w2);
                                float a = ((c >>> 24) & 0xFF) / 255f;
                                if (texture != null) {
                                        int t = texture.sample((int) (w0 * u0 + w1 * u1 + w2 * u2),
                                                        (int) (w0 * v0 + w1 * v1 + w2 * v2));
                                        float ta = ((t >>> 24) & 0xFF) / 255f;
                                        if (ta <= 0f) {
                                                continue;
                                        }
                                        c = modulate(c, t);
                                        a *= ta;
                                }
                                if (a <= 0f) {
                                        continue;
                                }
                                depth[index] = z;
                                color[index] = a >= 0.999f ? (0xFF000000 | (c & 0xFFFFFF))
                                                : blend(color[index], c, (int) (a * 255f));
                        }
                }
        }

        private static int blendColor(int c0, int c1, int c2, float w0, float w1, float w2) {
                int a = (int) (((c0 >>> 24) & 0xFF) * w0 + ((c1 >>> 24) & 0xFF) * w1
                                + ((c2 >>> 24) & 0xFF) * w2);
                int r = (int) (((c0 >> 16) & 0xFF) * w0 + ((c1 >> 16) & 0xFF) * w1
                                + ((c2 >> 16) & 0xFF) * w2);
                int g = (int) (((c0 >> 8) & 0xFF) * w0 + ((c1 >> 8) & 0xFF) * w1
                                + ((c2 >> 8) & 0xFF) * w2);
                int b = (int) ((c0 & 0xFF) * w0 + (c1 & 0xFF) * w1 + (c2 & 0xFF) * w2);
                return (a << 24) | (r << 16) | (g << 8) | b;
        }

        private static int modulate(int c, int t) {
                int a = ((c >>> 24) & 0xFF) * ((t >>> 24) & 0xFF) / 255;
                int r = ((c >> 16) & 0xFF) * ((t >> 16) & 0xFF) / 255;
                int g = ((c >> 8) & 0xFF) * ((t >> 8) & 0xFF) / 255;
                int b = (c & 0xFF) * (t & 0xFF) / 255;
                return (a << 24) | (r << 16) | (g << 8) | b;
        }

        private static int blend(int dst, int src, int alpha) {
                int da = 255 - alpha;
                int r = (((src >> 16) & 0xFF) * alpha + ((dst >> 16) & 0xFF) * da) / 255;
                int g = (((src >> 8) & 0xFF) * alpha + ((dst >> 8) & 0xFF) * da) / 255;
                int b = ((src & 0xFF) * alpha + (dst & 0xFF) * da) / 255;
                return 0xFF000000 | (r << 16) | (g << 8) | b;
        }
}
