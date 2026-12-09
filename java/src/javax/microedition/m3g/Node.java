/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public abstract class Node extends Transformable {
        public static final int NONE = 0;
        public static final int ORIGIN = 1;
        public static final int X_AXIS = 2;
        public static final int Y_AXIS = 3;
        public static final int Z_AXIS = 4;

        Group parent;
        int rendering = 1;
        int picking = 0;
        float alpha = 1f;
        int scope = -1;

        Node() {
        }

        public Node getParent() {
                return parent;
        }

        public void setAlphaFactor(float alpha) {
                if (alpha < 0f || alpha > 1f) {
                        throw new IllegalArgumentException();
                }
                this.alpha = alpha;
        }

        public float getAlphaFactor() {
                return alpha;
        }

        public void setRenderingEnable(boolean enable) {
                rendering = enable ? 1 : 0;
        }

        public boolean isRenderingEnabled() {
                return rendering != 0;
        }

        public void setPickingEnable(boolean enable) {
                picking = enable ? 1 : 0;
        }

        public boolean isPickingEnabled() {
                return picking != 0;
        }

        public void setScope(int scope) {
                this.scope = scope;
        }

        public int getScope() {
                return scope;
        }

        public void align(Node reference) {
                if (reference == null) {
                        return;
                }
                float[] m = transform.matrix;
                float[] r = reference.transform.matrix;
                for (int i = 0; i < 3; i++) {
                        int col = i * 4;
                        float len = (float) Math.sqrt(m[col] * m[col] + m[col + 1] * m[col + 1]
                                        + m[col + 2] * m[col + 2]);
                        if (len == 0f) {
                                continue;
                        }
                        for (int row = 0; row < 3; row++) {
                                m[col + row] = r[col + row] * len;
                        }
                }
        }

        public void getTransformTo(Node target, Transform transform) {
                if (transform == null) {
                        throw new NullPointerException();
                }
                float[] a = composite();
                if (target == null) {
                        transform.set(a);
                        return;
                }
                float[] b = target.composite();
                float[] inv = new float[16];
                if (Transform.invert(b, inv)) {
                        float[] out = new float[16];
                        Transform.multiply(inv, a, out);
                        transform.set(out);
                } else {
                        transform.set(a);
                }
        }

        @Override
        public Object3D find(int userID) {
                return super.find(userID);
        }

        @Override
        public int getReferences(Object3D[] references) {
                return 0;
        }
}
