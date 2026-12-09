/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package javax.microedition.m3g;

public class SkinnedMesh extends Mesh {
        private Group skeleton;

        public SkinnedMesh(VertexBuffer vertices, IndexBuffer[] triangles,
                           Appearance[] appearances, Group skeleton) {
                super(vertices, triangles, appearances);
                this.skeleton = skeleton;
        }

        public SkinnedMesh(VertexBuffer vertices, IndexBuffer triangles,
                           Appearance appearance, Group skeleton) {
                super(vertices, triangles, appearance);
                this.skeleton = skeleton;
        }

        public void addTransform(Node bone, int weight, int firstVertex, int numVertices) { }
        public void normalizeSkinWeights() { }
        public Group getSkeleton() { return skeleton; }
}
