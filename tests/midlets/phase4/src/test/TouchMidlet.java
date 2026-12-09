package test;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;

public class TouchMidlet extends MIDlet {
        private final class TouchCanvas extends Canvas {
                private int x = -1;
                private int y = -1;
                private int frames;

                TouchCanvas() {
                        TestSupport.log("pointer-events=" + hasPointerEvents()
                                        + " motion=" + hasPointerMotionEvents());
                }

                protected void pointerPressed(int px, int py) {
                        x = px;
                        y = py;
                        TestSupport.log("pointer-down=" + px + "," + py);
                }

                protected void pointerDragged(int px, int py) {
                        x = px;
                        y = py;
                        TestSupport.log("pointer-move=" + px + "," + py);
                }

                protected void pointerReleased(int px, int py) {
                        x = px;
                        y = py;
                        TestSupport.log("pointer-up=" + px + "," + py);
                }

                protected void paint(Graphics g) {
                        g.setColor(0xFF101830);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        g.setColor(0xFFFFFFFF);
                        g.drawString("Touch " + frames, 4, 4, Graphics.LEFT | Graphics.TOP);
                        if (x >= 0) {
                                g.setColor(0xFFFF8000);
                                g.fillRect(x - 5, y - 5, 10, 10);
                        }
                        if (++frames == 10) {
                                TestSupport.log("touch-render=ok");
                                Native.quit();
                        }
                }
        }

        public void startApp() {
                Display.getDisplay(this).setCurrent(new TouchCanvas());
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
