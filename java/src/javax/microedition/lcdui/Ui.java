/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package javax.microedition.lcdui;

import java.util.Vector;

import x2me.port.Native;

/** Shared palette, layout metrics and text helpers for the LCDUI widgets. */
final class Ui {
        static final int TITLE_HEIGHT = 14;
        static final int TICKER_HEIGHT = 12;
        static final int SOFTBAR_HEIGHT = 18;
        static final int PAD = 3;

        static final int BACKGROUND = 0xFFE8E8E8;
        static final int TEXT = 0xFF000000;
        static final int MUTED = 0xFF606060;
        static final int TITLE_BG = 0xFF3050A0;
        static final int TITLE_FG = 0xFFFFFFFF;
        static final int HIGHLIGHT = 0xFF3050A0;
        static final int HIGHLIGHT_FG = 0xFFFFFFFF;
        static final int BORDER = 0xFF808080;
        static final int FIELD_BG = 0xFFFFFFFF;
        static final int SOFT_BG = 0xFF202020;
        static final int SOFT_FG = 0xFFF0F0F0;

        private Ui() {
        }

        static int contentTop(Displayable d) {
                return (d.getTitle() != null ? TITLE_HEIGHT : 0)
                                + (d.getTicker() != null ? TICKER_HEIGHT : 0);
        }

        static int softBarHeight(Displayable d) {
                return d.hasCommands() ? SOFTBAR_HEIGHT : 0;
        }

        static int contentBottom(Displayable d) {
                return x2me.port.Screen.getHeight() - softBarHeight(d);
        }

        static int contentHeight(Displayable d) {
                return contentBottom(d) - contentTop(d);
        }

        static void drawBackground(Graphics g, Displayable d) {
                g.setColor(BACKGROUND);
                g.fillRect(0, 0, x2me.port.Screen.getWidth(), x2me.port.Screen.getHeight());
                drawTitleAndTicker(g, d);
        }

        static void drawTitleAndTicker(Graphics g, Displayable d) {
                int y = 0;
                if (d.getTitle() != null) {
                        g.setColor(TITLE_BG);
                        g.fillRect(0, 0, x2me.port.Screen.getWidth(), TITLE_HEIGHT);
                        g.setColor(TITLE_FG);
                        g.setFont(Font.getDefaultFont());
                        g.drawString(ellipsize(g, d.getTitle(), x2me.port.Screen.getWidth() - 8),
                                        4, TITLE_HEIGHT / 2, Graphics.LEFT | Graphics.VCENTER);
                        y += TITLE_HEIGHT;
                }
                Ticker ticker = d.getTicker();
                if (ticker != null) {
                        g.setColor(0xFF404040);
                        g.fillRect(0, y, x2me.port.Screen.getWidth(), TICKER_HEIGHT);
                        g.setColor(0xFFFFD040);
                        g.setFont(Font.getDefaultFont());
                        String text = ticker.getString();
                        int width = g.getFont().stringWidth(text);
                        int span = x2me.port.Screen.getWidth() + width + 8;
                        int offset = (int) ((Native.getTicks() / 12) % span);
                        g.drawString(text, x2me.port.Screen.getWidth() - offset, y + TICKER_HEIGHT / 2,
                                        Graphics.LEFT | Graphics.VCENTER);
                }
        }

        static String ellipsize(Graphics g, String text, int width) {
                if (text == null) {
                        return "";
                }
                if (g.getFont().stringWidth(text) <= width) {
                        return text;
                }
                int chars = width / Math.max(1, g.getFont().charWidth('M')) - 3;
                if (chars < 1) {
                        return "";
                }
                return text.substring(0, Math.min(chars, text.length())) + "...";
        }

        static String[] wrap(Graphics g, String text, int width) {
                if (text == null || text.length() == 0) {
                        return new String[]{""};
                }
                Vector lines = new Vector();
                String[] paragraphs = split(text, '\n');
                Font font = g.getFont();
                for (int p = 0; p < paragraphs.length; p++) {
                        String paragraph = paragraphs[p];
                        if (paragraph.length() == 0) {
                                lines.addElement("");
                                continue;
                        }
                        String line = "";
                        int start = 0;
                        while (start < paragraph.length()) {
                                int end = paragraph.indexOf(' ', start);
                                if (end < 0) {
                                        end = paragraph.length();
                                }
                                String word = paragraph.substring(start, end);
                                String candidate = line.length() == 0 ? word : line + " " + word;
                                if (line.length() > 0 && font.stringWidth(candidate) > width) {
                                        lines.addElement(line);
                                        line = word;
                                } else {
                                        line = candidate;
                                }
                                start = end + 1;
                        }
                        if (line.length() > 0) {
                                lines.addElement(line);
                        }
                }
                String[] result = new String[lines.size()];
                lines.copyInto(result);
                return result;
        }

        static String[] split(String text, char separator) {
                Vector parts = new Vector();
                int start = 0;
                for (int i = 0; i < text.length(); i++) {
                        if (text.charAt(i) == separator) {
                                parts.addElement(text.substring(start, i));
                                start = i + 1;
                        }
                }
                parts.addElement(text.substring(start));
                String[] result = new String[parts.size()];
                parts.copyInto(result);
                return result;
        }

        static int drawWrapped(Graphics g, String text, int x, int y, int width, int maxLines) {
                String[] lines = wrap(g, text, width);
                int count = maxLines <= 0 ? lines.length : Math.min(maxLines, lines.length);
                int lineHeight = g.getFont().getHeight();
                for (int i = 0; i < count; i++) {
                        g.drawString(lines[i], x, y + i * lineHeight, Graphics.LEFT | Graphics.TOP);
                }
                return count * lineHeight;
        }

        static int wrappedHeight(Graphics g, String text, int width) {
                return wrap(g, text, width).length * g.getFont().getHeight();
        }

        static void drawSoftBar(Graphics g, Displayable d, String left, String right, String center) {
                int y = x2me.port.Screen.getHeight() - SOFTBAR_HEIGHT;
                g.setColor(SOFT_BG);
                g.fillRect(0, y, x2me.port.Screen.getWidth(), SOFTBAR_HEIGHT);
                g.setColor(0xFF606060);
                g.drawLine(0, y, x2me.port.Screen.getWidth(), y);
                g.setColor(SOFT_FG);
                g.setFont(Font.getDefaultFont());
                if (left != null) {
                        g.drawString(left, 3, y + SOFTBAR_HEIGHT / 2, Graphics.LEFT | Graphics.VCENTER);
                }
                if (right != null && right.length() > 0) {
                        g.drawString(right, x2me.port.Screen.getWidth() - 3, y + SOFTBAR_HEIGHT / 2,
                                        Graphics.RIGHT | Graphics.VCENTER);
                }
                if (center != null && center.length() > 0) {
                        g.setColor(0xFFB0B0B0);
                        g.drawString(center, x2me.port.Screen.getWidth() / 2, y + SOFTBAR_HEIGHT / 2,
                                        Graphics.HCENTER | Graphics.VCENTER);
                }
        }

        static void drawMenu(Graphics g, Displayable d, int selected) {
                Command[] commands = d.getCommands();
                if (commands.length == 0) {
                        return;
                }
                int width = Math.min(180, x2me.port.Screen.getWidth() - 20);
                int row = 18;
                int height = commands.length * row + 8;
                int x = (x2me.port.Screen.getWidth() - width) / 2;
                int y = Math.max(4, (x2me.port.Screen.getHeight() - height) / 2);
                g.setColor(0xFFFFFFFF);
                g.fillRect(x, y, width, height);
                g.setColor(TITLE_BG);
                g.drawRect(x, y, width, height);
                g.drawRect(x + 1, y + 1, width - 2, height - 2);
                g.setFont(Font.getDefaultFont());
                for (int i = 0; i < commands.length; i++) {
                        int ty = y + 4 + i * row;
                        if (i == selected) {
                                g.setColor(HIGHLIGHT);
                                g.fillRect(x + 2, ty, width - 4, row);
                                g.setColor(HIGHLIGHT_FG);
                        } else {
                                g.setColor(TEXT);
                        }
                        g.drawString(commands[i].getLabel(), x + 6, ty + row / 2,
                                        Graphics.LEFT | Graphics.VCENTER);
                }
        }

        static String leftLabel(Displayable d) {
                Command[] commands = d.getCommands();
                if (commands.length == 0) {
                        return null;
                }
                if (commands.length <= 2) {
                        return commands[0].getLabel();
                }
                return "Menu";
        }

        static Command rightCommand(Displayable d) {
                Command[] commands = d.getCommands();
                if (commands.length <= 1) {
                        return commands.length == 1 ? commands[0] : null;
                }
                for (int i = commands.length - 1; i >= 0; i--) {
                        int type = commands[i].getCommandType();
                        if (type == Command.BACK || type == Command.EXIT
                                        || type == Command.CANCEL || type == Command.STOP) {
                                return commands[i];
                        }
                }
                return commands[commands.length - 1];
        }

        static String centerHint(Displayable d) {
                if (d instanceof List || d instanceof Form) {
                        return "Select";
                }
                if (d instanceof TextBox) {
                        return "Edit";
                }
                return "";
        }
}
