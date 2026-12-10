package test;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.midlet.MIDlet;
import x2me.port.Native;

/**
 * Regression MIDlet for the re-entrant repaint crash. paint() calls
 * repaint(), serviceRepaints() and flushGraphics(), which used to recurse
 * until the Java stack overflowed. Every frame also leaves dirty graphics
 * state behind so the harness can prove the state is reset per frame.
 */
public class RepaintMidlet extends MIDlet {
        private LoopCanvas canvas;

        public void startApp() {
                canvas = new LoopCanvas();
                Display.getDisplay(this).setCurrent(canvas);
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }

        private static final class LoopCanvas extends GameCanvas {
                private int frames;
                private boolean clipClean = true;
                private boolean stopped;

                LoopCanvas() {
                        super(false);
                }

                protected void paint(Graphics g) {
                        if (g.getClipX() != 0 || g.getClipY() != 0
                                        || g.getClipWidth() != getWidth()
                                        || g.getClipHeight() != getHeight()
                                        || g.getTranslateX() != 0 || g.getTranslateY() != 0) {
                                clipClean = false;
                        }
                        g.setColor(0x000080);
                        g.fillRect(0, 0, getWidth(), getHeight());

                        // The original crash: repaint from inside paint.
                        repaint();
                        serviceRepaints();
                        flushGraphics();

                        // Dirty state must not leak into the next frame.
                        g.setClip(8, 8, 16, 16);
                        g.setColor(0xFF0000);
                        g.translate(4, 4);
                        g.setFont(Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_LARGE));
                        g.drawString("frame " + frames, 2, 2, Graphics.TOP | Graphics.LEFT);

                        if (++frames == 30) {
                                Native.log("[TEST] repaint-frames=" + frames
                                                + " clip-clean=" + clipClean);
                                stopped = true;
                                Native.quit();
                        }
                }
        }
}
