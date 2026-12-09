package test;

import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.midlet.MIDlet;

import com.nokia.mid.ui.DeviceControl;
import com.nokia.mid.ui.DirectGraphics;
import com.nokia.mid.ui.DirectUtils;
import com.nokia.mid.ui.FullCanvas;

import x2me.port.Native;

public class CanvasMidlet extends MIDlet {
        private final class TestCanvas extends FullCanvas {
                private final Image icon = Image.createImage(16, 16, 0xFFFF8000);
                private int frames;

                TestCanvas() {
                        TestSupport.log("fullcanvas=" + getWidth() + "x" + getHeight()
                                        + " full=" + isFullScreen());
                }

                protected void paint(Graphics g) {
                        g.setColor(0xFF000000);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        DirectGraphics dg = DirectUtils.getDirectGraphics(g);
                        dg.setARGBColor(0xFF00C000);
                        dg.fillPolygon(new int[]{10, 80, 140}, 0, new int[]{30, 5, 30}, 0, 3, 0xFF00C000);
                        dg.drawTriangle(10, 60, 80, 35, 140, 60, 0xFFFFFF00);
                        dg.fillTriangle(20, 120, 60, 90, 100, 120, 0xFFC00000);
                        dg.drawImage(icon, 10, 150, Graphics.LEFT | Graphics.TOP, DirectGraphics.ROTATE_90);
                        int[] pixels = new int[16 * 16];
                        for (int i = 0; i < pixels.length; i++) {
                                pixels[i] = 0xFF0000FF;
                        }
                        dg.drawPixels(pixels, false, 0, 16, 40, 150, 16, 16, 0,
                                        DirectGraphics.TYPE_INT_8888_ARGB);
                        short[] p565 = new short[16 * 16];
                        for (int i = 0; i < p565.length; i++) {
                                p565[i] = (short) 0x07E0;
                        }
                        dg.drawPixels(p565, false, 0, 16, 70, 150, 16, 16, 0,
                                        DirectGraphics.TYPE_USHORT_565_RGB);
                        g.setColor(0xFFFFFFFF);
                        g.drawString("Nokia FullCanvas", 10, 190, Graphics.LEFT | Graphics.TOP);
                        g.drawString("alpha=" + dg.getAlphaComponent() + " format=" + dg.getNativePixelFormat(),
                                        10, 205, Graphics.LEFT | Graphics.TOP);
                        if (++frames > 20) {
                                Native.quit();
                        }
                }

                protected void keyPressed(int keyCode) {
                        TestSupport.log("canvas-key=" + keyCode);
                }

                protected void keyReleased(int keyCode) {
                        TestSupport.log("canvas-keyup=" + keyCode);
                }
        }

        public void startApp() {
                TestSupport.log("nokia-vibra=" + (DeviceControl.getUserInactivityTime() == 0));
                DeviceControl.startVibra(50, 100);
                DeviceControl.stopVibra();
                DeviceControl.setLights(0, 100);
                Display.getDisplay(this).setCurrent(new TestCanvas());
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
