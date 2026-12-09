/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Mesh extends Node {
        private VertexBuffer vertices;
        private IndexBuffer[] triangles;
        private Appearance[] appearances;

        public Mesh(VertexBuffer vertices, IndexBuffer[] triangles, Appearance[] appearances) {
                if (vertices == null || triangles == null) {
                        throw new NullPointerException();
                }
                if (triangles.length == 0 || appearances != null && appearances.length < triangles.length) {
                        throw new IllegalArgumentException();
                }
                for (int i = 0; i < triangles.length; i++) {
                        if (triangles[i] == null) {
                                throw new NullPointerException();
                        }
                }
                this.vertices = vertices;
                this.triangles = triangles;
                this.appearances = appearances == null ? new Appearance[triangles.length]
                                : appearances;
        }

        public Mesh(VertexBuffer vertices, IndexBuffer triangles, Appearance appearance) {
                this(vertices, new IndexBuffer[]{triangles},
                                new Appearance[]{appearance});
        }

        public void setAppearance(int index, Appearance appearance) {
                appearances[index] = appearance;
        }

        public Appearance getAppearance(int index) {
                return appearances[index];
        }

        public IndexBuffer getIndexBuffer(int index) {
                return triangles[index];
        }

        public VertexBuffer getVertexBuffer() {
                return vertices;
        }

        public int getSubmeshCount() {
                return triangles.length;
        }

        VertexBuffer vertexBuffer() {
                return vertices;
        }

        IndexBuffer indexBuffer(int index) {
                return triangles[index];
        }

        Appearance appearance(int index) {
                return appearances[index];
        }
}
