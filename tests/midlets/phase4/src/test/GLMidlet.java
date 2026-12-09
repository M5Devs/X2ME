package test;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;
import x2me.port.NativeGL;

public class GLMidlet extends MIDlet {
        private final class GLCanvas extends Canvas {
                GLCanvas() {
                        TestSupport.log("gles2-available=" + NativeGL.available());
                        int[] pixels = new int[32 * 32];
                        int ok = NativeGL.smokeTest(pixels, 32, 32);
                        TestSupport.log("gles2-smoke=" + ok);
                        if (ok != 0) {
                                int colored = 0;
                                for (int i = 0; i < pixels.length; i++) {
                                        if ((pixels[i] & 0xFFFFFF) != 0) {
                                                colored++;
                                        }
                                }
                                TestSupport.log("gles2-colored=" + colored);
                        }
                        Native.quit();
                }

                protected void paint(Graphics g) {
                        g.setColor(0xFF000000);
                        g.fillRect(0, 0, getWidth(), getHeight());
                }
        }

        public void startApp() {
                Display.getDisplay(this).setCurrent(new GLCanvas());
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
