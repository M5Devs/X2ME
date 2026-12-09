/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class CompositingMode extends Object3D {
        public static final int ALPHA = 64;
        public static final int ALPHA_ADD = 65;
        public static final int MODULATE = 66;
        public static final int MODULATE_X2 = 67;
        public static final int REPLACE = 68;

        private int blending = REPLACE;
        private boolean depthTest = true;
        private boolean depthWrite = true;
        private boolean alphaWrite = true;
        private float threshold = 0f;

        public CompositingMode() {
        }

        public void setBlending(int mode) { blending = mode; }
        public int getBlending() { return blending; }
        public void setDepthTestEnable(boolean enable) { depthTest = enable; }
        public boolean isDepthTestEnabled() { return depthTest; }
        public void setDepthWriteEnable(boolean enable) { depthWrite = enable; }
        public boolean isDepthWriteEnabled() { return depthWrite; }
        public void setAlphaWriteEnable(boolean enable) { alphaWrite = enable; }
        public boolean isAlphaWriteEnabled() { return alphaWrite; }
        public void setAlphaThreshold(float threshold) { this.threshold = threshold; }
        public float getAlphaThreshold() { return threshold; }
}
