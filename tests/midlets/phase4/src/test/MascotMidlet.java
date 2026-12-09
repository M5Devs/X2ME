package test;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

import com.mascotcapsule.micro3d.v3.AffineTrans;
import com.mascotcapsule.micro3d.v3.Effect3D;
import com.mascotcapsule.micro3d.v3.Figure;
import com.mascotcapsule.micro3d.v3.FigureLayout;
import com.mascotcapsule.micro3d.v3.Graphics3D;
import com.mascotcapsule.micro3d.v3.Light;

import x2me.port.Native;

public class MascotMidlet extends MIDlet {
        private final class SceneCanvas extends Canvas {
                private int frames;

                protected void paint(Graphics g) {
                        g.setColor(0xFF000000);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        Graphics3D g3d = new Graphics3D();
                        g3d.bind(g);
                        FigureLayout layout = new FigureLayout(null, 512, 512,
                                        getWidth() / 2, getHeight() / 2);
                        Effect3D effect = new Effect3D();
                        Light light = new Light();
                        effect.setLight(light);
                        Figure figure = new Figure(new byte[]{0});
                        g3d.drawFigure(figure, 0, 0, layout, effect);
                        g3d.flush();
                        g3d.release(g);
                        g.setColor(0xFFFFFFFF);
                        g.drawString("Mascot " + frames, 4, 4, Graphics.LEFT | Graphics.TOP);
                        if (++frames == 8) {
                                TestSupport.log("mascot-figure=ok");
                                Native.quit();
                        }
                }
        }

        public void startApp() {
                Display.getDisplay(this).setCurrent(new SceneCanvas());
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
