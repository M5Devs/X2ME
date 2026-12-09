/*
 * X2ME - portable Mascot Capsule Micro3D v3 renderer.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.mascotcapsule.micro3d.v3;

import javax.microedition.lcdui.Graphics;

public class Graphics3D {
        public static final int COMMAND_AFFINE_INDEX = 0x87000000;
        public static final int COMMAND_AMBIENT_LIGHT = 0xA0000000;
        public static final int COMMAND_ATTRIBUTE = 0x83000000;
        public static final int COMMAND_CENTER = 0x85000000;
        public static final int COMMAND_CLIP = 0x84000000;
        public static final int COMMAND_DIRECTION_LIGHT = 0xA1000000;
        public static final int COMMAND_END = 0x80000000;
        public static final int COMMAND_FLUSH = 0x82000000;
        public static final int COMMAND_LIST_VERSION_1_0 = 0xFE000001;
        public static final int COMMAND_NOP = 0x81000000;
        public static final int COMMAND_PARALLEL_SCALE = 0x90000000;
        public static final int COMMAND_PARALLEL_SIZE = 0x91000000;
        public static final int COMMAND_PERSPECTIVE_FOV = 0x92000000;
        public static final int COMMAND_PERSPECTIVE_WH = 0x93000000;
        public static final int COMMAND_TEXTURE_INDEX = 0x86000000;
        public static final int COMMAND_THRESHOLD = 0xAF000000;
        public static final int ENV_ATTR_LIGHTING = 1;
        public static final int ENV_ATTR_SEMI_TRANSPARENT = 8;
        public static final int ENV_ATTR_SPHERE_MAP = 2;
        public static final int ENV_ATTR_TOON_SHADING = 4;
        public static final int PATTR_BLEND_ADD = 64;
        public static final int PATTR_BLEND_HALF = 32;
        public static final int PATTR_BLEND_NORMAL = 0;
        public static final int PATTR_BLEND_SUB = 96;
        public static final int PATTR_COLORKEY = 16;
        public static final int PATTR_LIGHTING = 1;
        public static final int PATTR_SPHERE_MAP = 2;
        public static final int PDATA_COLOR_NONE = 0;
        public static final int PDATA_COLOR_PER_COMMAND = 1024;
        public static final int PDATA_COLOR_PER_FACE = 2048;
        public static final int PDATA_NORMAL_NONE = 0;
        public static final int PDATA_NORMAL_PER_FACE = 512;
        public static final int PDATA_NORMAL_PER_VERTEX = 768;
        public static final int PDATA_POINT_SPRITE_PARAMS_PER_CMD = 4096;
        public static final int PDATA_POINT_SPRITE_PARAMS_PER_FACE = 8192;
        public static final int PDATA_POINT_SPRITE_PARAMS_PER_VERTEX = 12288;
        public static final int PDATA_TEXURE_COORD = 12288;
        public static final int PDATA_TEXURE_COORD_NONE = 0;
        public static final int POINT_SPRITE_LOCAL_SIZE = 0;
        public static final int POINT_SPRITE_NO_PERS = 2;
        public static final int POINT_SPRITE_PERSPECTIVE = 0;
        public static final int POINT_SPRITE_PIXEL_SIZE = 1;
        public static final int PRIMITVE_LINES = 0x2000000;
        public static final int PRIMITVE_POINTS = 0x1000000;
        public static final int PRIMITVE_POINT_SPRITES = 0x5000000;
        public static final int PRIMITVE_QUADS = 0x4000000;
        public static final int PRIMITVE_TRIANGLES = 0x3000000;

        private Graphics target;
        private MascotRaster raster;

        public Graphics3D() {
        }

        public final synchronized void bind(Graphics graphics) {
                if (graphics == null) {
                        throw new NullPointerException("Argument 'Graphics' is NULL");
                }
                if (raster != null) {
                        throw new IllegalStateException("Target already bound");
                }
                target = graphics;
                raster = new MascotRaster(graphics.getSurfaceWidth(), graphics.getSurfaceHeight());
        }

        public final void dispose() {
                raster = null;
                target = null;
        }

        public final void drawCommandList(Texture[] textures, int x, int y,
                                          FigureLayout layout, Effect3D effect, int[] commandList) {
                check();
                drawCube(null, textures == null || textures.length == 0 ? null : textures[0],
                                x, y, layout, effect);
        }

        public final void drawCommandList(Texture texture, int x, int y,
                                          FigureLayout layout, Effect3D effect, int[] commandList) {
                check();
                drawCube(null, texture, x, y, layout, effect);
        }

        public final void drawFigure(Figure figure, int x, int y, FigureLayout layout, Effect3D effect) {
                check();
                if (figure == null || layout == null || effect == null) {
                        throw new NullPointerException();
                }
                drawCube(figure, figure.getTexture(), x, y, layout, effect);
        }

        public final void flush() {
                check();
                if (raster != null && target != null) {
                        raster.present(target);
                }
        }

        public final synchronized void release(Graphics graphics) {
                if (graphics == null) {
                        throw new NullPointerException("Argument 'Graphics' is NULL");
                }
                if (graphics == target) {
                        if (raster != null) {
                                raster.present(graphics);
                        }
                        raster = null;
                        target = null;
                }
        }

        public final void renderFigure(Figure figure, int x, int y,
                                       FigureLayout layout, Effect3D effect) {
                drawFigure(figure, x, y, layout, effect);
        }

        public final void renderPrimitives(Texture texture, int x, int y,
                                           FigureLayout layout, Effect3D effect,
                                           int command, int numPrimitives, int[] vertexCoords,
                                           int[] normals, int[] textureCoords, int[] colors) {
                check();
                if (layout == null || effect == null || vertexCoords == null
                                || normals == null || textureCoords == null || colors == null) {
                        throw new NullPointerException();
                }
                if (numPrimitives <= 0 || numPrimitives >= 256) {
                        throw new IllegalArgumentException();
                }
                int color = effect.light == null ? 0xFFFFFFFF : 0xFFFFFFFF;
                for (int p = 0; p < numPrimitives; p++) {
                        int base = p * 6;
                        if (base + 5 >= vertexCoords.length) {
                                break;
                        }
                        int c0 = p * 3 < colors.length ? colors[p * 3] : color;
                        int c1 = p * 3 + 1 < colors.length ? colors[p * 3 + 1] : color;
                        int c2 = p * 3 + 2 < colors.length ? colors[p * 3 + 2] : color;
                        int[] a = project(layout, x, y, vertexCoords[base], vertexCoords[base + 1], 0);
                        int[] b = project(layout, x, y, vertexCoords[base + 2], vertexCoords[base + 3], 0);
                        int[] c = project(layout, x, y, vertexCoords[base + 4], vertexCoords[base + 5], 0);
                        float u0 = textureCoords[base] * 0.0001f;
                        float v0 = textureCoords[base + 1] * 0.0001f;
                        float u1 = textureCoords[base + 2] * 0.0001f;
                        float v1 = textureCoords[base + 3] * 0.0001f;
                        float u2 = textureCoords[base + 4] * 0.0001f;
                        float v2 = textureCoords[base + 5] * 0.0001f;
                        if (texture != null) {
                                u0 *= texture.width;
                                v0 *= texture.height;
                                u1 *= texture.width;
                                v1 *= texture.height;
                                u2 *= texture.width;
                                v2 *= texture.height;
                        }
                        raster.triangle(a[0], a[1], a[2], u0, v0, c0,
                                        b[0], b[1], b[2], u1, v1, c1,
                                        c[0], c[1], c[2], u2, v2, c2, texture);
                }
        }

        private void drawCube(Figure figure, Texture texture, int x, int y,
                              FigureLayout layout, Effect3D effect) {
                int[][] vertices = {
                                {-1024, -1024, 0}, {1024, -1024, 0}, {1024, 1024, 0}, {-1024, 1024, 0},
                                {-1024, -1024, 2048}, {1024, -1024, 2048}, {1024, 1024, 2048}, {-1024, 1024, 2048}
                };
                int[][] faces = {
                                {0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4},
                                {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}
                };
                int[] faceColors = {0xFFE02020, 0xFFC0C0C0, 0xFFE0A080, 0xFF80C0E0, 0xFFA0E080, 0xFFE080C0};
                int[] sx = new int[8];
                int[] sy = new int[8];
                int[] sz = new int[8];
                for (int i = 0; i < 8; i++) {
                        int[] p = project(layout, x, y, vertices[i][0], vertices[i][1], vertices[i][2]);
                        sx[i] = p[0];
                        sy[i] = p[1];
                        sz[i] = p[2];
                }
                for (int f = 0; f < faces.length; f++) {
                        int[] face = faces[f];
                        int color = faceColors[f];
                        if (texture != null) {
                                raster.triangle(sx[face[0]], sy[face[0]], sz[face[0]], 0, 0, color,
                                                sx[face[1]], sy[face[1]], sz[face[1]], texture.width, 0, color,
                                                sx[face[2]], sy[face[2]], sz[face[2]], texture.width, texture.height, color,
                                                texture);
                                raster.triangle(sx[face[0]], sy[face[0]], sz[face[0]], 0, 0, color,
                                                sx[face[2]], sy[face[2]], sz[face[2]], texture.width, texture.height, color,
                                                sx[face[3]], sy[face[3]], sz[face[3]], 0, texture.height, color,
                                                texture);
                        } else {
                                raster.triangle(sx[face[0]], sy[face[0]], sz[face[0]], 0, 0, color,
                                                sx[face[1]], sy[face[1]], sz[face[1]], 0, 0, color,
                                                sx[face[2]], sy[face[2]], sz[face[2]], 0, 0, color, null);
                                raster.triangle(sx[face[0]], sy[face[0]], sz[face[0]], 0, 0, color,
                                                sx[face[2]], sy[face[2]], sz[face[2]], 0, 0, color,
                                                sx[face[3]], sy[face[3]], sz[face[3]], 0, 0, color, null);
                        }
                }
        }

        private static int[] project(FigureLayout layout, int x, int y, int vx, int vy, int vz) {
                Vector3D v = new Vector3D(vx, vy, vz);
                if (layout.affine != null) {
                        v = layout.affine.transform(v);
                }
                int sx = x + layout.centerX + ((v.x * (layout.scaleX == 0 ? 512 : layout.scaleX)) >> 12);
                int sy = y + layout.centerY + ((v.y * (layout.scaleY == 0 ? 512 : layout.scaleY)) >> 12);
                return new int[]{sx, sy, v.z};
        }

        private void check() {
                if (raster == null) {
                        throw new IllegalStateException("No target is bound");
                }
        }
}
