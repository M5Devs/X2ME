package test;

import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

public class AudioMidlet extends MIDlet {
        public void startApp() {
                TestSupport.log("audio-midlet-start");
                TestSupport.properties();
                TestSupport.audio();
                Display.getDisplay(this).setCurrent(new TestSupport.QuitCanvas() {
                        protected void draw(Graphics g) {
                                g.setColor(0xFF000000);
                                g.fillRect(0, 0, getWidth(), getHeight());
                                g.setColor(0xFFFFFFFF);
                                g.drawString("audio + props", 8, 8, Graphics.LEFT | Graphics.TOP);
                        }
                });
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
