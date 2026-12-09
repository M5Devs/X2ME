/*
 * X2ME - portable Mascot Capsule support.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.mascotcapsule.micro3d.v3;

import java.io.IOException;
import x2me.suite.SuiteContext;

public class ActionTable {
        final byte[] data;
        final int actions;

        public ActionTable(byte[] data) {
                if (data == null) {
                        throw new NullPointerException();
                }
                this.data = data;
                this.actions = data.length >= 4 ? Math.max(1, ((data[2] & 0xFF) << 8) | (data[3] & 0xFF)) : 1;
        }

        public ActionTable(String name) throws IOException {
                this(load(name));
        }

        public final void dispose() {
        }

        public final int getNumActions() {
                return actions;
        }

        public final int getNumFrames(int action) {
                return 1;
        }

        public final int getNumBones() {
                return 0;
        }

        private static byte[] load(String name) throws IOException {
                byte[] data = SuiteContext.readResource(name);
                if (data == null) {
                        throw new IOException("action table not found: " + name);
                }
                return data;
        }
}
