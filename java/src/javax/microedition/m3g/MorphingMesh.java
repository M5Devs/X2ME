/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package javax.microedition.m3g;

public class MorphingMesh extends Mesh {
        private final VertexBuffer[] targets;
        private final float[] weights;

        public MorphingMesh(VertexBuffer base, VertexBuffer[] targets, IndexBuffer[] triangles,
                            Appearance[] appearances) {
                super(base, triangles, appearances);
                this.targets = targets == null ? new VertexBuffer[0] : targets;
                this.weights = new float[this.targets.length];
        }

        public MorphingMesh(VertexBuffer base, VertexBuffer[] targets, IndexBuffer triangles,
                            Appearance appearance) {
                super(base, triangles, appearance);
                this.targets = targets == null ? new VertexBuffer[0] : targets;
                this.weights = new float[this.targets.length];
        }

        public int getMorphTargetCount() { return targets.length; }
        public VertexBuffer getMorphTarget(int index) { return targets[index]; }
        public void setWeights(float[] weights) {
                if (weights != null) {
                        for (int i = 0; i < this.weights.length && i < weights.length; i++) {
                                this.weights[i] = weights[i];
                        }
                }
        }
        public void getWeights(float[] weights) {
                if (weights != null) {
                        for (int i = 0; i < this.weights.length && i < weights.length; i++) {
                                weights[i] = this.weights[i];
                        }
                }
        }
}
