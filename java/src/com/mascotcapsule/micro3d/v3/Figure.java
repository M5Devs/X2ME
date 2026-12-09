/*
 * X2ME - portable Mascot Capsule support.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.mascotcapsule.micro3d.v3;

import java.io.IOException;
import x2me.suite.SuiteContext;

public class Figure {
        Texture[] textures;
        int textureIndex = -1;
        private final boolean builtIn;

        public Figure(byte[] data) {
                if (data == null) {
                        throw new NullPointerException();
                }
                builtIn = true;
        }

        public Figure(String name) throws IOException {
                byte[] data = SuiteContext.readResource(name);
                if (data == null) {
                        throw new IOException("figure not found: " + name);
                }
                builtIn = true;
        }

        public final void dispose() {
        }

        public final int getNumPattern() {
                return 1;
        }

        public final int getNumTextures() {
                return textures == null ? 0 : textures.length;
        }

        public final Texture getTexture() {
                if (textures == null || textureIndex < 0 || textureIndex >= textures.length) {
                        return null;
                }
                return textures[textureIndex];
        }

        public final void selectTexture(int idx) {
                if (idx < 0 || idx >= getNumTextures()) {
                        throw new IllegalArgumentException();
                }
                textureIndex = idx;
        }

        public final void setPattern(int idx) {
        }

        public final void setPosture(ActionTable actionTable, int action, int frame) {
                if (actionTable == null) {
                        throw new NullPointerException();
                }
        }

        public final void setTexture(Texture tex) {
                if (tex == null) {
                        throw new NullPointerException();
                }
                if (!tex.isForModel) {
                        throw new IllegalArgumentException();
                }
                textures = new Texture[]{tex};
                textureIndex = 0;
        }

        public final void setTexture(Texture[] tex) {
                if (tex == null) {
                        throw new NullPointerException();
                }
                if (tex.length == 0) {
                        throw new IllegalArgumentException();
                }
                for (int i = 0; i < tex.length; i++) {
                        if (tex[i] == null) {
                                throw new NullPointerException();
                        }
                        if (!tex[i].isForModel) {
                                throw new IllegalArgumentException();
                        }
                }
                textures = tex;
                textureIndex = -1;
        }

        boolean isBuiltIn() {
                return builtIn;
        }
}
