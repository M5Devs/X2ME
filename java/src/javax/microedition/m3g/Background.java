/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public class Background extends Object3D {
        public static final int BORDER = 32;
        public static final int REPEAT = 33;

        private int color = 0;
        private Image2D image;
        private int modeX = BORDER;
        private int modeY = BORDER;
        private boolean colorClear = true;
        private boolean depthClear = true;
        private int cropX;
        private int cropY;
        private int cropWidth;
        private int cropHeight;

        public Background() {
        }

        public void setColor(int argb) {
                color = argb;
        }

        public int getColor() {
                return color;
        }

        public void setImage(Image2D image) {
                this.image = image;
        }

        public Image2D getImage() {
                return image;
        }

        public void setImageMode(int modeX, int modeY) {
                this.modeX = modeX;
                this.modeY = modeY;
        }

        public int getImageModeX() {
                return modeX;
        }

        public int getImageModeY() {
                return modeY;
        }

        public void setColorClearEnable(boolean enable) {
                colorClear = enable;
        }

        public void setDepthClearEnable(boolean enable) {
                depthClear = enable;
        }

        public boolean isColorClearEnabled() {
                return colorClear;
        }

        public boolean isDepthClearEnabled() {
                return depthClear;
        }

        public void setCrop(int cropX, int cropY, int width, int height) {
                if (width < 0 || height < 0) {
                        throw new IllegalArgumentException();
                }
                this.cropX = cropX;
                this.cropY = cropY;
                this.cropWidth = width;
                this.cropHeight = height;
        }

        public int getCropX() {
                return cropX;
        }

        public int getCropY() {
                return cropY;
        }

        public int getCropWidth() {
                return cropWidth;
        }

        public int getCropHeight() {
                return cropHeight;
        }
}
