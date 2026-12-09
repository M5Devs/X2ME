/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public abstract class Transformable extends Object3D {
        final Transform transform = new Transform();

        Transformable() {
        }

        public void setOrientation(float angle, float ax, float ay, float az) {
                Transform t = new Transform();
                t.postRotate(angle, ax, ay, az);
                transform.set(t);
        }

        public void postRotate(float angle, float ax, float ay, float az) {
                transform.postRotate(angle, ax, ay, az);
        }

        public void preRotate(float angle, float ax, float ay, float az) {
                Transform t = new Transform();
                t.postRotate(angle, ax, ay, az);
                t.postMultiply(transform);
                transform.set(t);
        }

        public void getOrientation(float[] angleAxis) {
                // Orientation extraction is not needed by the renderer; report
                // the identity orientation rather than leaving stale data.
                if (angleAxis != null && angleAxis.length >= 4) {
                        angleAxis[0] = 0f;
                        angleAxis[1] = 0f;
                        angleAxis[2] = 1f;
                        angleAxis[3] = 0f;
                }
        }

        public void setScale(float sx, float sy, float sz) {
                Transform t = new Transform();
                t.postScale(sx, sy, sz);
                transform.set(t);
        }

        public void scale(float sx, float sy, float sz) {
                transform.postScale(sx, sy, sz);
        }

        public void getScale(float[] xyz) {
                if (xyz != null && xyz.length >= 3) {
                        xyz[0] = length(transform.matrix, 0);
                        xyz[1] = length(transform.matrix, 4);
                        xyz[2] = length(transform.matrix, 8);
                }
        }

        public void setTranslation(float tx, float ty, float tz) {
                transform.matrix[12] = tx;
                transform.matrix[13] = ty;
                transform.matrix[14] = tz;
        }

        public void translate(float tx, float ty, float tz) {
                transform.postTranslate(tx, ty, tz);
        }

        public void getTranslation(float[] xyz) {
                if (xyz != null && xyz.length >= 3) {
                        xyz[0] = transform.matrix[12];
                        xyz[1] = transform.matrix[13];
                        xyz[2] = transform.matrix[14];
                }
        }

        public void setTransform(Transform value) {
                if (value == null) {
                        throw new NullPointerException();
                }
                transform.set(value);
        }

        public void getTransform(Transform value) {
                if (value == null) {
                        throw new NullPointerException();
                }
                value.set(transform);
        }

        public void getCompositeTransform(Transform value) {
                if (value == null) {
                        throw new NullPointerException();
                }
                value.set(transform);
        }

        float[] composite() {
                return transform.copyMatrix();
        }

        private static float length(float[] m, int offset) {
                return (float) Math.sqrt(m[offset] * m[offset] + m[offset + 1] * m[offset + 1]
                                + m[offset + 2] * m[offset + 2]);
        }
}
