/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

public abstract class IndexBuffer extends Object3D {
        public abstract int getIndexCount();

        public abstract void getIndices(int[] indices);

        abstract int[] triangleIndices();
}
