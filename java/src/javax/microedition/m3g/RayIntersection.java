/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package javax.microedition.m3g;

public class RayIntersection {
        private float distance;
        private float[] ray = new float[3];
        private float[] normal = new float[3];
        private int submesh;
        private final float[] texture = new float[2];
        private int[] indices = new int[3];

        public RayIntersection() {
        }

        public float getDistance() { return distance; }
        public void getRay(float[] ray) { if (ray != null) System.arraycopy(this.ray, 0, ray, 0, 3); }
        public void getNormal(float[] normal) { if (normal != null) System.arraycopy(this.normal, 0, normal, 0, 3); }
        public int getSubmeshIndex() { return submesh; }
        public void getTextureCoordinate(int index, float[] tex) { if (tex != null && tex.length >= 2) { tex[0] = texture[0]; tex[1] = texture[1]; } }
        public void getIntersectedTriangle(int index, int[] vertices) { if (vertices != null) System.arraycopy(indices, 0, vertices, 0, 3); }
        public Node getIntersected() { return null; }
}
