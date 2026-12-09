/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class VertexBuffer extends Object3D {
        private VertexArray positions;
        private VertexArray normals;
        private VertexArray colors;
        private final VertexArray[] texCoords = new VertexArray[Defs.NUM_TEXTURE_UNITS];
        private float positionScale = 1f;
        private final float[] positionBias = new float[]{0f, 0f, 0f, 0f};
        private final float[] texScale = new float[Defs.NUM_TEXTURE_UNITS];
        private final float[][] texBias = new float[Defs.NUM_TEXTURE_UNITS][4];
        private int defaultColor = 0xFFFFFFFF;

        public VertexBuffer() {
                for (int i = 0; i < texScale.length; i++) {
                        texScale[i] = 1f;
                }
        }

        public int getVertexCount() {
                return positions == null ? 0 : positions.getVertexCount();
        }

        public void setPositions(VertexArray positions, float scale, float[] bias) {
                this.positions = positions;
                this.positionScale = scale;
                if (bias != null) {
                        for (int i = 0; i < positionBias.length && i < bias.length; i++) {
                                positionBias[i] = bias[i];
                        }
                }
        }

        public void setTexCoords(int index, VertexArray texCoords, float scale, float[] bias) {
                if (index < 0 || index >= this.texCoords.length) {
                        throw new IllegalArgumentException();
                }
                this.texCoords[index] = texCoords;
                texScale[index] = scale;
                if (bias != null) {
                        for (int i = 0; i < this.texBias[index].length && i < bias.length; i++) {
                                this.texBias[index][i] = bias[i];
                        }
                }
        }

        public void setNormals(VertexArray normals) {
                this.normals = normals;
        }

        public void setColors(VertexArray colors) {
                this.colors = colors;
        }

        public VertexArray getPositions(float[] scaleBias) {
                if (scaleBias != null && scaleBias.length >= 1) {
                        scaleBias[0] = positionScale;
                }
                return positions;
        }

        public VertexArray getTexCoords(int index, float[] scaleBias) {
                if (index < 0 || index >= texCoords.length) {
                        throw new IndexOutOfBoundsException();
                }
                if (scaleBias != null && scaleBias.length >= 1) {
                        scaleBias[0] = texScale[index];
                }
                return texCoords[index];
        }

        public VertexArray getNormals() {
                return normals;
        }

        public VertexArray getColors() {
                return colors;
        }

        public void setDefaultColor(int argb) {
                defaultColor = argb;
        }

        public int getDefaultColor() {
                return defaultColor;
        }

        VertexArray positions() { return positions; }
        VertexArray normals() { return normals; }
        VertexArray colors() { return colors; }
        VertexArray texCoords(int unit) { return texCoords[unit]; }
        float positionScale() { return positionScale; }
        float[] positionBias() { return positionBias; }
        float texScale(int unit) { return texScale[unit]; }
        float[] texBias(int unit) { return texBias[unit]; }
}
