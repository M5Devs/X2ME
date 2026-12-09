/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class World extends Group {
        private Camera camera;
        private Background background;

        public World() {
        }

        public void setActiveCamera(Camera camera) {
                this.camera = camera;
        }

        public Camera getActiveCamera() {
                return camera;
        }

        public void setBackground(Background background) {
                this.background = background;
        }

        public Background getBackground() {
                return background;
        }

        public boolean pick(int scope, float x, float y, Camera camera, RayIntersection ri) {
                return false;
        }
}
