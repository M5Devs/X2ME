/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class VertexArray extends Object3D {
        public static final int BYTE = 0;
        public static final int SHORT = 1;

        private final int numVertices;
        private final int numComponents;
        private final int componentSize;
        private final float[] values;

        public VertexArray(int numVertices, int numComponents, int componentSize) {
                if (numVertices <= 0 || numComponents < 1 || numComponents > 4
                                || componentSize < 1 || componentSize > 4) {
                        throw new IllegalArgumentException();
                }
                this.numVertices = numVertices;
                this.numComponents = numComponents;
                this.componentSize = componentSize;
                this.values = new float[numVertices * numComponents];
        }

        public void set(int startIndex, int length, short[] src) {
                check(startIndex, length, src == null ? 0 : src.length);
                int p = 0;
                for (int i = 0; i < length; i++) {
                        for (int c = 0; c < numComponents; c++) {
                                values[(startIndex + i) * numComponents + c] = src[p++];
                        }
                }
        }

        public void set(int startIndex, int length, byte[] src) {
                check(startIndex, length, src == null ? 0 : src.length);
                int p = 0;
                for (int i = 0; i < length; i++) {
                        for (int c = 0; c < numComponents; c++) {
                                values[(startIndex + i) * numComponents + c] = src[p++];
                        }
                }
        }

        public void set(int startIndex, int length, float[] src) {
                check(startIndex, length, src == null ? 0 : src.length);
                int p = 0;
                for (int i = 0; i < length; i++) {
                        for (int c = 0; c < numComponents; c++) {
                                values[(startIndex + i) * numComponents + c] = src[p++];
                        }
                }
        }

        public void get(int firstVertex, int numVertices, byte[] dst) {
                if (dst == null) {
                        throw new NullPointerException();
                }
                int p = 0;
                for (int i = 0; i < numVertices; i++) {
                        for (int c = 0; c < numComponents; c++) {
                                dst[p++] = (byte) values[(firstVertex + i) * numComponents + c];
                        }
                }
        }

        public void get(int firstVertex, int numVertices, short[] dst) {
                if (dst == null) {
                        throw new NullPointerException();
                }
                int p = 0;
                for (int i = 0; i < numVertices; i++) {
                        for (int c = 0; c < numComponents; c++) {
                                dst[p++] = (short) values[(firstVertex + i) * numComponents + c];
                        }
                }
        }

        public int getComponentCount() {
                return numComponents;
        }

        public int getComponentType() {
                return SHORT;
        }

        public int getVertexCount() {
                return numVertices;
        }

        float getComponent(int vertex, int component) {
                if (vertex < 0 || vertex >= numVertices || component < 0 || component >= numComponents) {
                        return 0f;
                }
                return values[vertex * numComponents + component];
        }

        float getNormalized(int vertex, int component) {
                float value = getComponent(vertex, component);
                if (value > 127f) {
                        return value / 32767f;
                }
                return value / 127f;
        }

        float getColor(int vertex, int component) {
                float value = getComponent(vertex, component);
                if (value < 0f) {
                        value += 256f;
                }
                return value / 255f;
        }

        private void check(int startIndex, int length, int srcLength) {
                if (startIndex < 0 || length < 0 || startIndex + length > numVertices
                                || srcLength < length * numComponents) {
                        throw new IllegalArgumentException();
                }
        }
}
