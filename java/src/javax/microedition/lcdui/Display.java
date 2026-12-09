/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2015-2016 Nickolay Savchenko
 * Copyright 2017-2018 Nikita Shakarun
 * Copyright 2022-2023 Arman Jussupgaliyev
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * MODIFIED FOR X2ME: replaced the Android event queue and View plumbing with
 * synchronous painting into the shared ARGB screen surface, plus a portable
 * softkey bar, command menu and Alert timeout handling.
 */

package javax.microedition.lcdui;

import javax.microedition.media.impl.PlayerImpl;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;
import x2me.port.Screen;

public class Display {
        public static final int LIST_ELEMENT = 1;
        public static final int CHOICE_GROUP_ELEMENT = 2;
        public static final int ALERT = 3;

        public static final int COLOR_BACKGROUND = 0;
        public static final int COLOR_FOREGROUND = 1;
        public static final int COLOR_HIGHLIGHTED_BACKGROUND = 2;
        public static final int COLOR_HIGHLIGHTED_FOREGROUND = 3;
        public static final int COLOR_BORDER = 4;
        public static final int COLOR_HIGHLIGHTED_BORDER = 5;

        private static final int[] COLORS = {
                        0xFFE8E8E8, 0xFF000000, 0xFF3050A0,
                        0xFFFFFFFF, 0xFF808080, 0xFF3050A0
        };

        private static Display instance;

        private final Graphics screenGraphics;
        private Displayable current;
        private Displayable previous;
        private Displayable alertNext;
        private long alertDeadline;
        private boolean menuOpen;
        private int menuIndex;
        private boolean quitRequested;

        public static Display getDisplay(MIDlet midlet) {
                if (instance == null) {
                        instance = new Display();
                }
                return instance;
        }

        private Display() {
                screenGraphics = new Graphics(x2me.port.Screen.getPixels(), x2me.port.Screen.getWidth(), x2me.port.Screen.getHeight());
        }

        public void setCurrent(Displayable disp) {
                if (disp == current) {
                        return;
                }
                if (current != null) {
                        current.hideNotify();
                        previous = current;
                }
                current = disp;
                alertNext = null;
                menuOpen = false;
                if (disp instanceof Alert) {
                        Alert alert = (Alert) disp;
                        int timeout = alert.getTimeout();
                        alertDeadline = timeout > 0 ? Native.getTicks() + timeout : 0;
                        if (alert.getType() != null) {
                                alert.getType().playSound(this);
                        }
                } else {
                        alertDeadline = 0;
                }
                if (disp != null) {
                        disp.showNotify();
                        repaint();
                }
        }

        public void setCurrent(Alert alert, Displayable next) {
                if (alert == null) {
                        throw new NullPointerException();
                }
                setCurrent(alert);
                alertNext = next;
        }

        public Displayable getCurrent() {
                return current;
        }

        public void callSerially(Runnable r) {
                if (r != null) {
                        r.run();
                }
        }

        public boolean flashBacklight(int duration) {
                return true;
        }

        public boolean vibrate(int duration) {
                Native.vibrate(duration);
                return true;
        }

        public int numAlphaLevels() {
                return 256;
        }

        public int numColors() {
                return Integer.MAX_VALUE;
        }

        public int getBestImageHeight(int imageType) {
                return x2me.port.Screen.getHeight();
        }

        public int getBestImageWidth(int imageType) {
                return x2me.port.Screen.getWidth();
        }

        public int getBorderStyle(boolean highlighted) {
                return highlighted ? Graphics.SOLID : Graphics.DOTTED;
        }

        public int getColor(int colorSpecifier) {
                return COLORS[colorSpecifier];
        }

        public boolean isColor() {
                return true;
        }

        /** Called by the frame loop: timers, media callbacks and Alert timeout. */
        public void tick() {
                PlayerImpl.tickAll();
                if (current instanceof Alert && alertDeadline > 0 && Native.getTicks() >= alertDeadline) {
                        dismissAlert();
                }
        }

        void dismissAlert() {
                if (!(current instanceof Alert)) {
                        return;
                }
                Displayable next = alertNext != null ? alertNext : previous;
                alertNext = null;
                if (next != null) {
                        setCurrent(next);
                } else {
                        alertDeadline = 0;
                }
        }

        /**
         * Paints the current displayable into the shared screen surface and
         * presents it. Called by the frame loop and by Canvas.repaint().
         */
        public void repaint() {
                if (current == null) {
                        return;
                }
                screenGraphics.reset();
                current.paint(screenGraphics);
                if (current.hasCommands()) {
                        Ui.drawSoftBar(screenGraphics, current, Ui.leftLabel(current),
                                        Ui.rightCommand(current) != null
                                                        ? Ui.rightCommand(current).getLabel() : null,
                                        Ui.centerHint(current));
                }
                if (menuOpen) {
                        Ui.drawMenu(screenGraphics, current, menuIndex);
                }
                Screen.present();
        }

        /** Blits an offscreen buffer region to the display (GameCanvas.flushGraphics). */
        public void flush(Image image, int x, int y, int width, int height) {
                if (image == null) {
                        return;
                }
                screenGraphics.reset();
                screenGraphics.drawRegion(image, x, y, width, height, Graphics.TRANS_NONE,
                                0, 0, Graphics.TOP | Graphics.LEFT);
        }

        public void dispatchKeyEvent(int type, int keyCode) {
                if (current == null) {
                        return;
                }
                if (menuOpen) {
                        handleMenuKey(type, keyCode);
                        return;
                }
                if (current instanceof Canvas) {
                        Canvas canvas = (Canvas) current;
                        if ((keyCode == Canvas.KEY_SOFT_LEFT || keyCode == Canvas.KEY_SOFT_RIGHT)
                                        && current.hasCommands()) {
                                if (type == Native.KEY_EVENT_DOWN) {
                                        handleCommandKey(keyCode);
                                }
                                return;
                        }
                        switch (type) {
                                case Native.KEY_EVENT_DOWN:
                                        canvas.postKeyPressed(keyCode);
                                        break;
                                case Native.KEY_EVENT_UP:
                                        canvas.postKeyReleased(keyCode);
                                        break;
                                case Native.KEY_EVENT_REPEAT:
                                        canvas.postKeyRepeated(keyCode);
                                        break;
                                default:
                                        break;
                        }
                        return;
                }
                if (type == Native.KEY_EVENT_UP) {
                        return;
                }
                if (keyCode == Canvas.KEY_SOFT_LEFT || keyCode == Canvas.KEY_SOFT_RIGHT) {
                        handleCommandKey(keyCode);
                        return;
                }
                if (current.handleKeyEvent(type, keyCode)) {
                        repaint();
                }
        }

        public void dispatchPointerEvent(int type, int x, int y) {
                if (current == null || !(current instanceof Canvas)) {
                        return;
                }
                Canvas canvas = (Canvas) current;
                switch (type) {
                        case Native.POINTER_EVENT_DOWN:
                                canvas.postPointerPressed(x, y);
                                break;
                        case Native.POINTER_EVENT_UP:
                                canvas.postPointerReleased(x, y);
                                break;
                        case Native.POINTER_EVENT_MOVE:
                                canvas.postPointerDragged(x, y);
                                break;
                        default:
                                return;
                }
                repaint();
        }

        private void handleCommandKey(int keyCode) {
                Command[] commands = current.getCommands();
                if (commands.length == 0) {
                        return;
                }
                if (keyCode == Canvas.KEY_SOFT_LEFT) {
                        if (commands.length <= 2) {
                                fire(commands[0]);
                        } else {
                                menuOpen = true;
                                menuIndex = 0;
                                repaint();
                        }
                } else {
                        Command right = Ui.rightCommand(current);
                        if (right != null) {
                                fire(right);
                        }
                }
        }

        private void handleMenuKey(int type, int keyCode) {
                if (type == Native.KEY_EVENT_UP) {
                        return;
                }
                Command[] commands = current.getCommands();
                if (commands.length == 0) {
                        menuOpen = false;
                        return;
                }
                if (keyCode == Canvas.KEY_SOFT_RIGHT) {
                        menuOpen = false;
                        repaint();
                        return;
                }
                if (keyCode == Canvas.KEY_UP) {
                        menuIndex = (menuIndex + commands.length - 1) % commands.length;
                        repaint();
                        return;
                }
                if (keyCode == Canvas.KEY_DOWN) {
                        menuIndex = (menuIndex + 1) % commands.length;
                        repaint();
                        return;
                }
                if (keyCode == Canvas.KEY_FIRE || keyCode == Canvas.KEY_SOFT_LEFT) {
                        menuOpen = false;
                        fire(commands[menuIndex]);
                }
        }

        private void fire(Command command) {
                CommandListener listener = current.getCommandListener();
                if (listener != null) {
                        try {
                                listener.commandAction(command, current);
                        } catch (Throwable t) {
                                Native.log("[ui] commandAction failed: " + t);
                        }
                }
                repaint();
        }

        public void requestQuit() {
                quitRequested = true;
        }

        public boolean isQuitRequested() {
                return quitRequested;
        }
}
