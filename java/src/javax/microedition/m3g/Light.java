/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Light extends Node {
        public static final int AMBIENT = 128;
        public static final int DIRECTIONAL = 129;
        public static final int OMNI = 130;
        public static final int SPOT = 131;

        private int mode = AMBIENT;
        private int color = 0xFFFFFF;
        private float intensity = 1f;
        private float spotAngle = 45f;
        private float spotExponent = 0f;
        private float constant = 1f;
        private float linear;
        private float quadratic;

        public Light() {
        }

        public void setIntensity(float intensity) {
                this.intensity = intensity;
        }

        public float getIntensity() {
                return intensity;
        }

        public void setColor(int rgb) {
                color = rgb & 0xFFFFFF;
        }

        public int getColor() {
                return color;
        }

        public void setMode(int mode) {
                if (mode != AMBIENT && mode != DIRECTIONAL && mode != OMNI && mode != SPOT) {
                        throw new IllegalArgumentException();
                }
                this.mode = mode;
        }

        public int getMode() {
                return mode;
        }

        public void setSpotAngle(float angle) {
                spotAngle = angle;
        }

        public float getSpotAngle() {
                return spotAngle;
        }

        public void setSpotExponent(float exponent) {
                spotExponent = exponent;
        }

        public float getSpotExponent() {
                return spotExponent;
        }

        public void setAttenuation(float constant, float linear, float quadratic) {
                this.constant = constant;
                this.linear = linear;
                this.quadratic = quadratic;
        }

        public float getConstantAttenuation() {
                return constant;
        }

        public float getLinearAttenuation() {
                return linear;
        }

        public float getQuadraticAttenuation() {
                return quadratic;
        }
}
