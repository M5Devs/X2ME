/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Fog extends Object3D {
        public static final int LINEAR = 80;
        public static final int EXPONENTIAL = 81;

        private int mode = LINEAR;
        private int color = 0;
        private float near = 0f;
        private float far = 1f;
        private float density = 1f;

        public Fog() {
        }

        public void setMode(int mode) { this.mode = mode; }
        public int getMode() { return mode; }
        public void setColor(int rgb) { color = rgb; }
        public int getColor() { return color; }
        public void setLinear(float near, float far) { this.near = near; this.far = far; }
        public float getNearDistance() { return near; }
        public float getFarDistance() { return far; }
        public void setDensity(float density) { this.density = density; }
        public float getDensity() { return density; }
}
