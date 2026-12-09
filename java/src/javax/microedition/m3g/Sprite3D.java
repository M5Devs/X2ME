/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Sprite3D extends Node {
        public static final int MODE = 0;

        private Image2D image;
        private int cropX;
        private int cropY;
        private int cropWidth;
        private int cropHeight;

        public Sprite3D(boolean scaled, Image2D image, Appearance appearance) {
                this.image = image;
        }

        public void setImage(Image2D image) {
                this.image = image;
        }

        public Image2D getImage() {
                return image;
        }

        public void setCrop(int x, int y, int width, int height) {
                cropX = x;
                cropY = y;
                cropWidth = width;
                cropHeight = height;
        }

        public int getCropX() { return cropX; }
        public int getCropY() { return cropY; }
        public int getCropWidth() { return cropWidth; }
        public int getCropHeight() { return cropHeight; }

        Image2D image() { return image; }
}
