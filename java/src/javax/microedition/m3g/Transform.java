/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

/** 4x4 column-major transform, compatible with the M3G Transform API. */
public class Transform {
        final float[] matrix = new float[16];

        public Transform() {
                setIdentity();
        }

        public Transform(Transform other) {
                if (other == null) {
                        throw new NullPointerException();
                }
                System.arraycopy(other.matrix, 0, matrix, 0, 16);
        }

        public void setIdentity() {
                for (int i = 0; i < 16; i++) {
                        matrix[i] = 0f;
                }
                matrix[0] = matrix[5] = matrix[10] = matrix[15] = 1f;
        }

        public void set(Transform transform) {
                if (transform == null) {
                        throw new NullPointerException();
                }
                System.arraycopy(transform.matrix, 0, matrix, 0, 16);
        }

        public void set(float[] values) {
                if (values == null || values.length < 16) {
                        throw new IllegalArgumentException();
                }
                System.arraycopy(values, 0, matrix, 0, 16);
        }

        public void get(float[] values) {
                if (values == null || values.length < 16) {
                        throw new IllegalArgumentException();
                }
                System.arraycopy(matrix, 0, values, 0, 16);
        }

        public void invert() {
                float[] inv = new float[16];
                if (!invert(matrix, inv)) {
                        throw new ArithmeticException("singular transform");
                }
                System.arraycopy(inv, 0, matrix, 0, 16);
        }

        public void transpose() {
                for (int r = 0; r < 4; r++) {
                        for (int c = r + 1; c < 4; c++) {
                                int a = c * 4 + r;
                                int b = r * 4 + c;
                                float t = matrix[a];
                                matrix[a] = matrix[b];
                                matrix[b] = t;
                        }
                }
        }

        public void postMultiply(Transform transform) {
                multiply(matrix, transform.matrix, matrix);
        }

        public void postScale(float sx, float sy, float sz) {
                for (int r = 0; r < 4; r++) {
                        matrix[r] *= sx;
                        matrix[4 + r] *= sy;
                        matrix[8 + r] *= sz;
                }
        }

        public void postRotate(float angle, float ax, float ay, float az) {
                float len = (float) Math.sqrt(ax * ax + ay * ay + az * az);
                if (len == 0f) {
                        return;
                }
                ax /= len;
                ay /= len;
                az /= len;
                float rad = (float) Math.toRadians(angle);
                float c = (float) Math.cos(rad);
                float s = (float) Math.sin(rad);
                float t = 1f - c;
                float[] r = new float[16];
                r[0] = t * ax * ax + c;
                r[1] = t * ax * ay + s * az;
                r[2] = t * ax * az - s * ay;
                r[4] = t * ax * ay - s * az;
                r[5] = t * ay * ay + c;
                r[6] = t * ay * az + s * ax;
                r[8] = t * ax * az + s * ay;
                r[9] = t * ay * az - s * ax;
                r[10] = t * az * az + c;
                r[15] = 1f;
                multiply(matrix, r, matrix);
        }

        public void postRotateQuat(float qx, float qy, float qz, float qw) {
                float n = (float) Math.sqrt(qx * qx + qy * qy + qz * qz + qw * qw);
                if (n == 0f) {
                        return;
                }
                qx /= n;
                qy /= n;
                qz /= n;
                qw /= n;
                float[] r = new float[16];
                r[0] = 1 - 2 * (qy * qy + qz * qz);
                r[1] = 2 * (qx * qy + qz * qw);
                r[2] = 2 * (qx * qz - qy * qw);
                r[4] = 2 * (qx * qy - qz * qw);
                r[5] = 1 - 2 * (qx * qx + qz * qz);
                r[6] = 2 * (qy * qz + qx * qw);
                r[8] = 2 * (qx * qz + qy * qw);
                r[9] = 2 * (qy * qz - qx * qw);
                r[10] = 1 - 2 * (qx * qx + qy * qy);
                r[15] = 1f;
                multiply(matrix, r, matrix);
        }

        public void postTranslate(float tx, float ty, float tz) {
                matrix[12] += matrix[0] * tx + matrix[4] * ty + matrix[8] * tz;
                matrix[13] += matrix[1] * tx + matrix[5] * ty + matrix[9] * tz;
                matrix[14] += matrix[2] * tx + matrix[6] * ty + matrix[10] * tz;
                matrix[15] += matrix[3] * tx + matrix[7] * ty + matrix[11] * tz;
        }

        public void transform(float[] vectors) {
                if (vectors == null || vectors.length % 4 != 0) {
                        throw new IllegalArgumentException();
                }
                for (int i = 0; i < vectors.length; i += 4) {
                        transformPoint(vectors, i);
                }
        }

        public void transform(VertexArray in, float[] out, boolean w) {
                if (in == null || out == null) {
                        throw new NullPointerException();
                }
                int count = in.getVertexCount();
                int comps = in.getComponentCount();
                for (int i = 0; i < count; i++) {
                        float x = in.getComponent(i, 0);
                        float y = comps > 1 ? in.getComponent(i, 1) : 0f;
                        float z = comps > 2 ? in.getComponent(i, 2) : 0f;
                        float tw = 1f;
                        float ox = matrix[0] * x + matrix[4] * y + matrix[8] * z + matrix[12];
                        float oy = matrix[1] * x + matrix[5] * y + matrix[9] * z + matrix[13];
                        float oz = matrix[2] * x + matrix[6] * y + matrix[10] * z + matrix[14];
                        if (w) {
                                tw = matrix[3] * x + matrix[7] * y + matrix[11] * z + matrix[15];
                        }
                        out[i * 4] = ox;
                        out[i * 4 + 1] = oy;
                        out[i * 4 + 2] = oz;
                        out[i * 4 + 3] = tw;
                }
        }

        void transformPoint(float[] p, int offset) {
                float x = p[offset];
                float y = p[offset + 1];
                float z = p[offset + 2];
                float w = p[offset + 3];
                p[offset] = matrix[0] * x + matrix[4] * y + matrix[8] * z + matrix[12] * w;
                p[offset + 1] = matrix[1] * x + matrix[5] * y + matrix[9] * z + matrix[13] * w;
                p[offset + 2] = matrix[2] * x + matrix[6] * y + matrix[10] * z + matrix[14] * w;
                p[offset + 3] = matrix[3] * x + matrix[7] * y + matrix[11] * z + matrix[15] * w;
        }

        float[] copyMatrix() {
                float[] copy = new float[16];
                System.arraycopy(matrix, 0, copy, 0, 16);
                return copy;
        }

        static void multiply(float[] a, float[] b, float[] out) {
                float[] tmp = new float[16];
                for (int c = 0; c < 4; c++) {
                        for (int r = 0; r < 4; r++) {
                                tmp[c * 4 + r] = a[r] * b[c * 4]
                                                + a[4 + r] * b[c * 4 + 1]
                                                + a[8 + r] * b[c * 4 + 2]
                                                + a[12 + r] * b[c * 4 + 3];
                        }
                }
                System.arraycopy(tmp, 0, out, 0, 16);
        }

        static boolean invert(float[] m, float[] out) {
                float[] inv = new float[16];
                inv[0] = m[5] * m[10] * m[15] - m[5] * m[11] * m[14] - m[9] * m[6] * m[15]
                                + m[9] * m[7] * m[14] + m[13] * m[6] * m[11] - m[13] * m[7] * m[10];
                inv[4] = -m[4] * m[10] * m[15] + m[4] * m[11] * m[14] + m[8] * m[6] * m[15]
                                - m[8] * m[7] * m[14] - m[12] * m[6] * m[11] + m[12] * m[7] * m[10];
                inv[8] = m[4] * m[9] * m[15] - m[4] * m[11] * m[13] - m[8] * m[5] * m[15]
                                + m[8] * m[7] * m[13] + m[12] * m[5] * m[11] - m[12] * m[7] * m[9];
                inv[12] = -m[4] * m[9] * m[14] + m[4] * m[10] * m[13] + m[8] * m[5] * m[14]
                                - m[8] * m[6] * m[13] - m[12] * m[5] * m[10] + m[12] * m[6] * m[9];
                inv[1] = -m[1] * m[10] * m[15] + m[1] * m[11] * m[14] + m[9] * m[2] * m[15]
                                - m[9] * m[3] * m[14] - m[13] * m[2] * m[11] + m[13] * m[3] * m[10];
                inv[5] = m[0] * m[10] * m[15] - m[0] * m[11] * m[14] - m[8] * m[2] * m[15]
                                + m[8] * m[3] * m[14] + m[12] * m[2] * m[11] - m[12] * m[3] * m[10];
                inv[9] = -m[0] * m[9] * m[15] + m[0] * m[11] * m[13] + m[8] * m[1] * m[15]
                                - m[8] * m[3] * m[13] - m[12] * m[1] * m[11] + m[12] * m[3] * m[9];
                inv[13] = m[0] * m[9] * m[14] - m[0] * m[10] * m[13] - m[8] * m[1] * m[14]
                                + m[8] * m[2] * m[13] + m[12] * m[1] * m[10] - m[12] * m[2] * m[9];
                inv[2] = m[1] * m[6] * m[15] - m[1] * m[7] * m[14] - m[5] * m[2] * m[15]
                                + m[5] * m[3] * m[14] + m[13] * m[2] * m[7] - m[13] * m[3] * m[6];
                inv[6] = -m[0] * m[6] * m[15] + m[0] * m[7] * m[14] + m[4] * m[2] * m[15]
                                - m[4] * m[3] * m[14] - m[12] * m[2] * m[7] + m[12] * m[3] * m[6];
                inv[10] = m[0] * m[5] * m[15] - m[0] * m[7] * m[13] - m[4] * m[1] * m[15]
                                + m[4] * m[3] * m[13] + m[12] * m[1] * m[7] - m[12] * m[3] * m[5];
                inv[14] = -m[0] * m[5] * m[14] + m[0] * m[6] * m[13] + m[4] * m[1] * m[14]
                                - m[4] * m[2] * m[13] - m[12] * m[1] * m[6] + m[12] * m[2] * m[5];
                inv[3] = -m[1] * m[6] * m[11] + m[1] * m[7] * m[10] + m[5] * m[2] * m[11]
                                - m[5] * m[3] * m[10] - m[9] * m[2] * m[7] + m[9] * m[3] * m[6];
                inv[7] = m[0] * m[6] * m[11] - m[0] * m[7] * m[10] - m[4] * m[2] * m[11]
                                + m[4] * m[3] * m[10] + m[8] * m[2] * m[7] - m[8] * m[3] * m[6];
                inv[11] = -m[0] * m[5] * m[11] + m[0] * m[7] * m[9] + m[4] * m[1] * m[11]
                                - m[4] * m[3] * m[9] - m[8] * m[1] * m[7] + m[8] * m[3] * m[5];
                inv[15] = m[0] * m[5] * m[10] - m[0] * m[6] * m[9] - m[4] * m[1] * m[10]
                                + m[4] * m[2] * m[9] + m[8] * m[1] * m[6] - m[8] * m[2] * m[5];
                float det = m[0] * inv[0] + m[1] * inv[4] + m[2] * inv[8] + m[3] * inv[12];
                if (det == 0f) {
                        return false;
                }
                det = 1f / det;
                for (int i = 0; i < 16; i++) {
                        out[i] = inv[i] * det;
                }
                return true;
        }
}
