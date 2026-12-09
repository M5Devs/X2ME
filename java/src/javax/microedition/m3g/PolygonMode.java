/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class PolygonMode extends Object3D {
        public static final int POINT = 168;
        public static final int LINE = 169;
        public static final int FILL = 170;
        public static final int CULL_BACK = 160;
        public static final int CULL_FRONT = 161;
        public static final int CULL_NONE = 162;
        public static final int SHADE_FLAT = 164;
        public static final int SHADE_SMOOTH = 165;
        public static final int WINDING_CCW = 166;
        public static final int WINDING_CW = 167;

        private int culling = CULL_BACK;
        private int shading = SHADE_SMOOTH;
        private int winding = WINDING_CCW;
        private boolean twoSided;
        private boolean localCamera;
        private boolean perspective = true;

        public PolygonMode() {
        }

        public void setCulling(int mode) { culling = mode; }
        public int getCulling() { return culling; }
        public void setShading(int mode) { shading = mode; }
        public int getShading() { return shading; }
        public void setWinding(int mode) { winding = mode; }
        public int getWinding() { return winding; }
        public void setTwoSidedLightingEnable(boolean enable) { twoSided = enable; }
        public boolean isTwoSidedLightingEnabled() { return twoSided; }
        public void setLocalCameraLightingEnable(boolean enable) { localCamera = enable; }
        public boolean isLocalCameraLightingEnabled() { return localCamera; }
        public void setPerspectiveCorrectionEnable(boolean enable) { perspective = enable; }
        public boolean isPerspectiveCorrectionEnabled() { return perspective; }
}
