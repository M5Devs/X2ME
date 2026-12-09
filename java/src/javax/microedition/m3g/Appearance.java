/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Appearance extends Object3D {
        private CompositingMode compositingMode;
        private Fog fog;
        private Material material;
        private PolygonMode polygonMode;
        private final Texture2D[] textures = new Texture2D[Defs.NUM_TEXTURE_UNITS];
        private int layer;

        public Appearance() {
        }

        public void setCompositingMode(CompositingMode compositingMode) {
                this.compositingMode = compositingMode;
        }

        public CompositingMode getCompositingMode() {
                return compositingMode;
        }

        public void setFog(Fog fog) {
                this.fog = fog;
        }

        public Fog getFog() {
                return fog;
        }

        public void setPolygonMode(PolygonMode polygonMode) {
                this.polygonMode = polygonMode;
        }

        public PolygonMode getPolygonMode() {
                return polygonMode;
        }

        public void setLayer(int layer) {
                this.layer = layer;
        }

        public int getLayer() {
                return layer;
        }

        public void setMaterial(Material material) {
                this.material = material;
        }

        public Material getMaterial() {
                return material;
        }

        public void setTexture(int unit, Texture2D texture) {
                if (unit < 0 || unit >= textures.length) {
                        throw new IllegalArgumentException();
                }
                textures[unit] = texture;
        }

        public Texture2D getTexture(int unit) {
                if (unit < 0 || unit >= textures.length) {
                        throw new IllegalArgumentException();
                }
                return textures[unit];
        }

        Texture2D texture(int unit) {
                return textures[unit];
        }
}
