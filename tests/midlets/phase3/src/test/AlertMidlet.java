package test;

import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.AlertType;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

public class AlertMidlet extends MIDlet {
        private static boolean returned;

        public void startApp() {
                Display display = Display.getDisplay(this);
                Alert alert = new Alert("Phase 3 Alert", "Saved successfully", null, AlertType.INFO);
                alert.setTimeout(300);
                TestSupport.log("alert-shown timeout=" + alert.getTimeout());
                display.setCurrent(alert, new TestSupport.QuitCanvas() {
                        protected void draw(Graphics g) {
                                if (!returned) {
                                        returned = true;
                                        TestSupport.log("alert-return=yes");
                                }
                                g.setColor(0xFF000000);
                                g.fillRect(0, 0, getWidth(), getHeight());
                                g.setColor(0xFFFFFFFF);
                                g.drawString("after alert", 8, 8, Graphics.LEFT | Graphics.TOP);
                        }
                });
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
