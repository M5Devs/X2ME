/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Camera extends Node {
        public static final int GENERIC = 48;
        public static final int PARALLEL = 49;
        public static final int PERSPECTIVE = 50;

        private int type = GENERIC;
        private float fovy;
        private float height;
        private float aspect = 1f;
        private float near = 0.1f;
        private float far = 1000f;
        private final Transform generic = new Transform();

        public Camera() {
        }

        public void setParallel(float height, float aspectRatio, float near, float far) {
                this.type = PARALLEL;
                this.height = height;
                this.aspect = aspectRatio;
                this.near = near;
                this.far = far;
        }

        public void setPerspective(float fovy, float aspectRatio, float near, float far) {
                this.type = PERSPECTIVE;
                this.fovy = fovy;
                this.aspect = aspectRatio;
                this.near = near;
                this.far = far;
        }

        public void setGeneric(Transform transform) {
                if (transform == null) {
                        throw new NullPointerException();
                }
                generic.set(transform);
                type = GENERIC;
        }

        public int getProjection(Transform transform) {
                if (transform != null) {
                        transform.set(projection());
                }
                return type;
        }

        public int getProjection(float[] params) {
                if (params == null || params.length < 4) {
                        throw new IllegalArgumentException();
                }
                if (type == PARALLEL) {
                        params[0] = height;
                        params[1] = aspect;
                        params[2] = near;
                        params[3] = far;
                } else {
                        params[0] = fovy;
                        params[1] = aspect;
                        params[2] = near;
                        params[3] = far;
                }
                return type;
        }

        Transform projection() {
                Transform t = new Transform();
                if (type == PARALLEL) {
                        float h = height > 0f ? height : 2f;
                        float w = h * aspect;
                        t.matrix[0] = 2f / w;
                        t.matrix[5] = 2f / h;
                        t.matrix[10] = -2f / (far - near);
                        t.matrix[14] = -(far + near) / (far - near);
                        t.matrix[15] = 1f;
                } else if (type == PERSPECTIVE) {
                        float f = 1f / (float) Math.tan(Math.toRadians(fovy) * 0.5f);
                        t.matrix[0] = f / (aspect > 0f ? aspect : 1f);
                        t.matrix[5] = f;
                        t.matrix[10] = (far + near) / (near - far);
                        t.matrix[11] = -1f;
                        t.matrix[14] = 2f * far * near / (near - far);
                        t.matrix[15] = 0f;
                } else {
                        t.set(generic);
                }
                return t;
        }
}
