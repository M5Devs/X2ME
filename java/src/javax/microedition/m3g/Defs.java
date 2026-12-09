/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

final class Defs {
        static final int MAX_LIGHTS = 8;
        static final int MAX_TEXTURE_DIMENSION = 4096;
        static final int MAX_VIEWPORT_WIDTH = 4096;
        static final int MAX_VIEWPORT_HEIGHT = 4096;
        static final int MAX_VIEWPORT_DIMENSION = 4096;
        static final int NUM_TEXTURE_UNITS = 2;
        static final boolean supportTrueColor = true;
        static final boolean supportDithering = true;
        static final boolean supportAntialiasing = false;
        static final boolean supportMipmapping = false;
        static final boolean supportPerspectiveCorrection = true;
        static final boolean supportLocalCameraLighting = false;

        private Defs() {
        }
}
