package test;

import javax.microedition.lcdui.Choice;
import javax.microedition.lcdui.ChoiceGroup;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.Gauge;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.ImageItem;
import javax.microedition.lcdui.Item;
import javax.microedition.lcdui.ItemStateListener;
import javax.microedition.lcdui.Spacer;
import javax.microedition.lcdui.StringItem;
import javax.microedition.lcdui.TextField;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;

public class FormMidlet extends MIDlet implements CommandListener, ItemStateListener {
        private Display display;
        private Form form;
        private Gauge gauge;
        private ChoiceGroup choice;
        private TextField field;

        public void startApp() {
                display = Display.getDisplay(this);
                form = new Form("Phase 3 Form");
                gauge = new Gauge("Volume", true, 10, 5);
                choice = new ChoiceGroup("Mode", Choice.EXCLUSIVE, new String[]{"Easy", "Hard"}, null);
                field = new TextField("Name", "ab", 12, TextField.ANY);
                form.append(new StringItem("Title", "Form widget smoke test"));
                form.append(new ImageItem("Icon", Image.createImage(16, 16, 0xFF3080C0),
                                ImageItem.LAYOUT_CENTER, "icon"));
                form.append(gauge);
                form.append(choice);
                form.append(field);
                form.append(new Spacer(10, 12));
                form.addCommand(new Command("Submit", Command.SCREEN, 1));
                form.addCommand(new Command("Back", Command.BACK, 2));
                form.addCommand(new Command("Info", Command.SCREEN, 3));
                form.setCommandListener(this);
                form.setItemStateListener(this);
                TestSupport.log("form-shown items=" + form.size());
                display.setCurrent(form);
        }

        public void itemStateChanged(Item item) {
                if (item == gauge) {
                        TestSupport.log("form-gauge-changed=" + gauge.getValue());
                } else if (item == choice) {
                        TestSupport.log("form-choice-changed=" + choice.getSelectedIndex());
                } else {
                        TestSupport.log("form-state-changed");
                }
        }

        public void commandAction(Command c, Displayable d) {
                TestSupport.log("form-cmd=" + c.getLabel() + " gauge=" + gauge.getValue()
                                + " choice=" + choice.getSelectedIndex() + " text=" + field.getString());
                if (c.getCommandType() == Command.BACK || c.getLabel().equals("Submit")) {
                        Native.quit();
                }
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
