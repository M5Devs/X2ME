/*
 * Nokia API for MicroEmulator
 * Copyright (C) 2003 Markus Heberling <markus@heberling.net>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * MODIFIED FOR X2ME: portable Canvas backend, no Android dependencies.
 */

package com.nokia.mid.ui;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;

public abstract class FullCanvas extends Canvas {
        public static final int KEY_SOFTKEY1 = -6;
        public static final int KEY_SOFTKEY2 = -7;
        public static final int KEY_SEND = -10;
        public static final int KEY_END = -11;
        public static final int KEY_SOFTKEY3 = -5;
        public static final int KEY_UP_ARROW = -1;
        public static final int KEY_DOWN_ARROW = -2;
        public static final int KEY_LEFT_ARROW = -3;
        public static final int KEY_RIGHT_ARROW = -4;

        protected FullCanvas() {
                super(true);
        }

        @Override
        public void addCommand(Command cmd) {
                throw new IllegalStateException("commands are not supported by FullCanvas");
        }

        @Override
        public void setCommandListener(CommandListener listener) {
                throw new IllegalStateException("commands are not supported by FullCanvas");
        }
}
