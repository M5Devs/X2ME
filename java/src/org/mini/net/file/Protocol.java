/*
 * X2ME - JSR-75 file protocol for the miniJVM GCF.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package org.mini.net.file;

import java.io.IOException;

import javax.microedition.io.Connection;
import javax.microedition.io.file.FileConnectionImpl;

import com.sun.cldc.io.ConnectionBaseInterface;

public class Protocol implements ConnectionBaseInterface {
        public Connection openPrim(String name, int mode, boolean timeouts) throws IOException {
                return new FileConnectionImpl(name, mode);
        }
}
