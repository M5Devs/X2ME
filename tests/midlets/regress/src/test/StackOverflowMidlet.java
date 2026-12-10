package test;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;
import x2me.port.Native;

/**
 * Regression MIDlet for unbounded Java recursion. A runaway paint()/update()
 * used to abort the emulator; the VM must raise a catchable
 * java.lang.StackOverflowError with a printable Java trace instead.
 */
public class StackOverflowMidlet extends MIDlet {
        private Canvas canvas;

        public void startApp() {
                canvas = new OverflowCanvas();
                Display.getDisplay(this).setCurrent(canvas);
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }

        private static final class OverflowCanvas extends Canvas {
                private boolean tested;

                protected void paint(Graphics g) {
                        if (!tested) {
                                tested = true;
                                try {
                                        recurse(0);
                                        Native.log("[TEST] recursion returned (unexpected)");
                                } catch (StackOverflowError e) {
                                        Native.log("[TEST] caught " + e.getClass().getName());
                                        e.printStackTrace();
                                }
                        }
                        g.setColor(0x000080);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        Native.log("[TEST] overflow-survived frames-alive=true");
                        Native.quit();
                }

                private int recurse(int depth) {
                        return recurse(depth + 1) + 1;
                }
        }
}
