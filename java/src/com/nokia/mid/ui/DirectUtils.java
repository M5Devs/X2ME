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
 * MODIFIED FOR X2ME: portable Image backend, no Android BitmapFactory.
 */

package com.nokia.mid.ui;

import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

public class DirectUtils {
        private static final int SMALL_FONT = 1;
        private static final int MEDIUM_FONT = 2;
        private static final int LARGE_FONT = 3;
        private static final int MEDIUM_BOLD_FONT = 4;

        public static DirectGraphics getDirectGraphics(Graphics g) {
                return new DirectGraphicsImp(g);
        }

        public static Image createImage(byte[] imageData, int imageOffset, int imageLength) {
                Image decoded = Image.createImage(imageData, imageOffset, imageLength);
                Image mutable = Image.createImage(decoded.getWidth(), decoded.getHeight());
                mutable.getGraphics().drawImage(decoded, 0, 0, Graphics.LEFT | Graphics.TOP);
                return mutable;
        }

        public static Image createImage(int width, int height, int argb) {
                return Image.createImage(width, height, argb);
        }

        public static Font getFont(int identifier) {
                switch (identifier) {
                        case SMALL_FONT:
                                return Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_SMALL);
                        case LARGE_FONT:
                                return Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_LARGE);
                        case MEDIUM_BOLD_FONT:
                                return Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_MEDIUM);
                        case MEDIUM_FONT:
                        default:
                                return Font.getDefaultFont();
                }
        }

        public static Font getFont(int face, int style, int height) {
                int size = height >= 16 ? Font.SIZE_LARGE : height <= 9 ? Font.SIZE_SMALL : Font.SIZE_MEDIUM;
                return Font.getFont(face, style, size);
        }

        public static boolean setHeader(Displayable displayable, String headerText, Image headerImage,
                                        int headerTextColor, int headerBgColor, int headerDividerColor) {
                return false;
        }
}
