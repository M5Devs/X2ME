/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package javax.microedition.m3g;

public class KeyframeSequence extends Object3D {
        public static final int CONSTANT = 192;
        public static final int LINEAR = 193;
        public static final int SPLINE = 194;
        public static final int SLERP = 195;
        public static final int SQUAD = 196;
        public static final int STEP = 197;

        private final int keyframes;
        private final int components;
        private final int interpolation;
        private int duration;
        private int repeat = 1;
        private int encoding;
        private final float[] values;

        public KeyframeSequence(int numKeyframes, int numComponents, int interpolation) {
                if (numKeyframes <= 0 || numComponents <= 0) {
                        throw new IllegalArgumentException();
                }
                this.keyframes = numKeyframes;
                this.components = numComponents;
                this.interpolation = interpolation;
                this.values = new float[numKeyframes * numComponents];
        }

        public void setKeyframe(int index, int time, float[] value) {
                if (index < 0 || index >= keyframes || value == null || value.length < components) {
                        throw new IllegalArgumentException();
                }
                for (int i = 0; i < components; i++) {
                        values[index * components + i] = value[i];
                }
                if (time > duration) {
                        duration = time;
                }
        }

        public void setDuration(int duration) { this.duration = duration; }
        public int getDuration() { return duration; }
        public void setRepeatMode(int repeat) { this.repeat = repeat; }
        public int getRepeatMode() { return repeat; }
        public void setValidRange(int first, int last) { }
        public int getKeyframeCount() { return keyframes; }
        public int getComponentCount() { return components; }
        public int getInterpolationType() { return interpolation; }
        public void setEncoding(int encoding) { this.encoding = encoding; }
        public int getEncoding() { return encoding; }
}
