/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package test;

import java.io.InputStream;

import javax.microedition.io.Connector;
import javax.microedition.io.HttpConnection;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;

/** Exercises the miniJVM GCF/HTTP implementation against a local test server. */
public class NetMidlet extends MIDlet {
        public void startApp() {
                Display.getDisplay(this).setCurrent(new Canvas() {
                        protected void paint(Graphics g) {
                                g.setColor(0x000000);
                                g.fillRect(0, 0, getWidth(), getHeight());
                        }
                });
                String url = getAppProperty("X2ME-Test-URL");
                Native.log("[TEST] net-url=" + url);
                HttpConnection connection = null;
                InputStream stream = null;
                try {
                        connection = (HttpConnection) Connector.open(url, Connector.READ);
                        connection.setRequestMethod(HttpConnection.GET);
                        int code = connection.getResponseCode();
                        Native.log("[TEST] net-code=" + code);
                        stream = connection.openInputStream();
                        byte[] buffer = new byte[64];
                        int count = stream.read(buffer);
                        String body = count > 0 ? new String(buffer, 0, count).trim() : "";
                        Native.log("[TEST] net-body=" + body);
                } catch (Throwable t) {
                        Native.log("[TEST] net-error=" + t);
                } finally {
                        try {
                                if (stream != null) {
                                        stream.close();
                                }
                        } catch (Throwable ignored) {
                        }
                        try {
                                if (connection != null) {
                                        connection.close();
                                }
                        } catch (Throwable ignored) {
                        }
                }
                notifyDestroyed();
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
