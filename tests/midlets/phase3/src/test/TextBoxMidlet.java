package test;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.TextBox;
import javax.microedition.lcdui.TextField;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;

public class TextBoxMidlet extends MIDlet implements CommandListener {
        private TextBox box;

        public void startApp() {
                box = new TextBox("Phase 3 Text", "Hi", 20, TextField.ANY);
                box.addCommand(new Command("Done", Command.SCREEN, 1));
                box.addCommand(new Command("Back", Command.BACK, 2));
                box.setCommandListener(this);
                TestSupport.log("textbox-shown=" + box.getString());
                Display.getDisplay(this).setCurrent(box);
        }

        public void commandAction(Command c, Displayable d) {
                TestSupport.log("textbox-cmd=" + c.getLabel() + " text=" + box.getString()
                                + " caret=" + box.getCaretPosition());
                Native.quit();
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
