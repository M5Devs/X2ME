/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Material extends Object3D {
        public static final int AMBIENT = 1024;
        public static final int DIFFUSE = 2048;
        public static final int EMISSIVE = 4096;
        public static final int SPECULAR = 8192;

        private int ambient = 0xFF3F3F3F;
        private int diffuse = 0xFFCCCCCC;
        private int emissive = 0xFF000000;
        private int specular = 0xFF000000;
        private float shininess = 0f;
        private boolean vertexColors;

        public Material() {
        }

        public void setColor(int target, int argb) {
                switch (target) {
                case AMBIENT: ambient = argb; break;
                case DIFFUSE: diffuse = argb; break;
                case EMISSIVE: emissive = argb; break;
                case SPECULAR: specular = argb; break;
                default: throw new IllegalArgumentException();
                }
        }

        public int getColor(int target) {
                switch (target) {
                case AMBIENT: return ambient;
                case DIFFUSE: return diffuse;
                case EMISSIVE: return emissive;
                case SPECULAR: return specular;
                default: throw new IllegalArgumentException();
                }
        }

        public void setShininess(float shininess) {
                this.shininess = shininess;
        }

        public float getShininess() {
                return shininess;
        }

        public void setVertexColorTrackingEnable(boolean enable) {
                vertexColors = enable;
        }

        public boolean isVertexColorTrackingEnabled() {
                return vertexColors;
        }
}
