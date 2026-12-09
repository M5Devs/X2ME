/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class TriangleStripArray extends IndexBuffer {
        private final int[] indices;

        public TriangleStripArray(int firstIndex, int[] stripLengths) {
                if (firstIndex < 0 || stripLengths == null) {
                        throw new IllegalArgumentException();
                }
                int total = 0;
                for (int i = 0; i < stripLengths.length; i++) {
                        total += Math.max(0, stripLengths[i] - 2) * 3;
                }
                indices = new int[total];
                int p = 0;
                int base = firstIndex;
                for (int i = 0; i < stripLengths.length; i++) {
                        int n = stripLengths[i];
                        for (int j = 0; j < n - 2; j++) {
                                if ((j & 1) == 0) {
                                        indices[p++] = base + j;
                                        indices[p++] = base + j + 1;
                                        indices[p++] = base + j + 2;
                                } else {
                                        indices[p++] = base + j + 1;
                                        indices[p++] = base + j;
                                        indices[p++] = base + j + 2;
                                }
                        }
                        base += n;
                }
        }

        public TriangleStripArray(int[] indices, int[] stripLengths) {
                if (indices == null || stripLengths == null) {
                        throw new NullPointerException();
                }
                int total = 0;
                for (int i = 0; i < stripLengths.length; i++) {
                        total += Math.max(0, stripLengths[i] - 2) * 3;
                }
                this.indices = new int[total];
                int p = 0;
                int base = 0;
                for (int i = 0; i < stripLengths.length; i++) {
                        int n = stripLengths[i];
                        for (int j = 0; j < n - 2; j++) {
                                if ((j & 1) == 0) {
                                        this.indices[p++] = indices[base + j];
                                        this.indices[p++] = indices[base + j + 1];
                                        this.indices[p++] = indices[base + j + 2];
                                } else {
                                        this.indices[p++] = indices[base + j + 1];
                                        this.indices[p++] = indices[base + j];
                                        this.indices[p++] = indices[base + j + 2];
                                }
                        }
                        base += n;
                }
        }

        public int getIndexCount() {
                return indices.length;
        }

        public void getIndices(int[] dst) {
                if (dst == null || dst.length < indices.length) {
                        throw new IllegalArgumentException();
                }
                System.arraycopy(indices, 0, dst, 0, indices.length);
        }

        int[] triangleIndices() {
                return indices;
        }
}
