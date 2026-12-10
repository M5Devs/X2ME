package test;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

/**
 * Regression MIDlet for key mapping. Every press is checked against
 * Canvas.getGameAction() and logged as {@code [TEST] key=<code> action=<n>
 * expect=<n> pass=<bool>}, so the harness can inject the codes the virtual
 * keypad sends (-1..-7, digits, star, pound) and prove they reach the game as
 * the right actions.
 */
public class KeyMapMidlet extends MIDlet {
        private static final int[] KEYS = {
                        Canvas.KEY_UP, Canvas.KEY_DOWN, Canvas.KEY_LEFT, Canvas.KEY_RIGHT,
                        Canvas.KEY_FIRE, Canvas.KEY_SOFT_LEFT, Canvas.KEY_SOFT_RIGHT,
                        Canvas.KEY_NUM2, Canvas.KEY_NUM8, Canvas.KEY_NUM4, Canvas.KEY_NUM6,
                        Canvas.KEY_NUM5, Canvas.KEY_NUM7, Canvas.KEY_NUM9, Canvas.KEY_STAR,
                        Canvas.KEY_POUND,
        };

        private static final int[] EXPECTED = {
                        Canvas.UP, Canvas.DOWN, Canvas.LEFT, Canvas.RIGHT,
                        Canvas.FIRE, 0, 0,
                        Canvas.UP, Canvas.DOWN, Canvas.LEFT, Canvas.RIGHT,
                        Canvas.FIRE, Canvas.GAME_A, Canvas.GAME_B, Canvas.GAME_C,
                        Canvas.GAME_D,
        };

        private KeyCanvas canvas;

        public void startApp() {
                canvas = new KeyCanvas();
                Display.getDisplay(this).setCurrent(canvas);
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }

        private static final class KeyCanvas extends Canvas {
                private int presses;
                private int releases;
                private int failures;

                protected void paint(Graphics g) {
                        g.setColor(0x101820);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        g.setColor(0x40FF80);
                        g.drawString("keys " + presses + "/" + releases, 4, 4,
                                        Graphics.TOP | Graphics.LEFT);
                }

                protected void keyPressed(int keyCode) {
                        presses++;
                        int expected = expectedAction(keyCode);
                        int actual = getGameAction(keyCode);
                        boolean pass = actual == expected;
                        if (!pass) {
                                failures++;
                        }
                        System.out.println("[TEST] key=" + keyCode + " action=" + actual
                                        + " expect=" + expected + " pass=" + pass);
                        repaint();
                }

                protected void keyReleased(int keyCode) {
                        releases++;
                        System.out.println("[TEST] release=" + keyCode);
                        repaint();
                }

                private static int expectedAction(int keyCode) {
                        for (int i = 0; i < KEYS.length; i++) {
                                if (KEYS[i] == keyCode) {
                                        return EXPECTED[i];
                                }
                        }
                        return 0;
                }
        }
}
