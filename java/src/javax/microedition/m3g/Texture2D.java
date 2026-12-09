/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;


public class Texture2D extends Transformable {
        public static final int FILTER_BASE_LEVEL = 208;
        public static final int FILTER_LINEAR = 209;
        public static final int FILTER_NEAREST = 210;
        public static final int FUNC_ADD = 224;
        public static final int FUNC_BLEND = 225;
        public static final int FUNC_DECAL = 226;
        public static final int FUNC_MODULATE = 227;
        public static final int FUNC_REPLACE = 228;
        public static final int WRAP_CLAMP = 240;
        public static final int WRAP_REPEAT = 241;

        private Image2D image;
        private int levelFilter = FILTER_BASE_LEVEL;
        private int imageFilter = FILTER_NEAREST;
        private int wrapS = WRAP_REPEAT;
        private int wrapT = WRAP_REPEAT;
        private int blending = FUNC_MODULATE;
        private int blendColor = 0xFFFFFF;

        public Texture2D(Image2D image) {
                this.image = image;
        }

        public void setImage(Image2D image) {
                this.image = image;
        }

        public Image2D getImage() {
                return image;
        }

        public void setFiltering(int levelFilter, int imageFilter) {
                this.levelFilter = levelFilter;
                this.imageFilter = imageFilter;
        }

        public void setWrapping(int wrapS, int wrapT) {
                this.wrapS = wrapS;
                this.wrapT = wrapT;
        }

        public int getWrappingS() {
                return wrapS;
        }

        public int getWrappingT() {
                return wrapT;
        }

        public void setBlending(int func) {
                blending = func;
        }

        public int getBlending() {
                return blending;
        }

        public void setBlendColor(int rgb) {
                blendColor = rgb & 0xFFFFFF;
        }

        public int getBlendColor() {
                return blendColor;
        }

        public int getImageFilter() {
                return imageFilter;
        }

        public int getLevelFilter() {
                return levelFilter;
        }

        int sample(float u, float v) {
                if (image == null) {
                        return 0xFFFFFFFF;
                }
                float su = u;
                float sv = v;
                if (wrapS == WRAP_REPEAT || wrapT == WRAP_REPEAT) {
                        su = su - (float) Math.floor(su);
                        sv = sv - (float) Math.floor(sv);
                } else {
                        su = Math.max(0f, Math.min(1f, su));
                        sv = Math.max(0f, Math.min(1f, sv));
                }
                int x = (int) (su * image.getWidth());
                int y = (int) (sv * image.getHeight());
                if (x >= image.getWidth()) {
                        x = image.getWidth() - 1;
                }
                if (y >= image.getHeight()) {
                        y = image.getHeight() - 1;
                }
                return image.sample(x, y);
        }
}
