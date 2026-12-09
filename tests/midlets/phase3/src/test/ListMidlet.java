package test;

import javax.microedition.lcdui.Choice;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.List;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;

public class ListMidlet extends MIDlet implements CommandListener {
        private Display display;
        private List list;
        private Command open;
        private Command quit;

        public void startApp() {
                display = Display.getDisplay(this);

                List exclusive = new List("Exclusive", Choice.EXCLUSIVE);
                exclusive.append("One", null);
                exclusive.append("Two", null);
                exclusive.setSelectedIndex(1, true);
                TestSupport.log("list-exclusive=" + exclusive.getSelectedIndex());

                List multiple = new List("Multiple", Choice.MULTIPLE);
                multiple.append("A", null);
                multiple.append("B", null);
                multiple.append("C", null);
                multiple.setSelectedFlags(new boolean[]{true, false, true});
                boolean[] flags = new boolean[3];
                multiple.getSelectedFlags(flags);
                TestSupport.log("list-multiple=" + flags[0] + "," + flags[1] + "," + flags[2]);

                List implicit = new List("Implicit", Choice.IMPLICIT);
                implicit.append("X", null);
                implicit.append("Y", null);
                implicit.setSelectedIndex(1, true);
                TestSupport.log("list-implicit=" + implicit.getSelectedIndex());

                list = new List("Phase 3 List", Choice.EXCLUSIVE,
                                new String[]{"Alpha", "Beta", "Gamma"}, null);
                open = new Command("Open", Command.SCREEN, 1);
                quit = new Command("Quit", Command.EXIT, 2);
                list.addCommand(open);
                list.addCommand(new Command("Info", Command.SCREEN, 3));
                list.addCommand(quit);
                list.setSelectCommand(open);
                list.setCommandListener(this);
                TestSupport.log("list-shown items=" + list.size());
                display.setCurrent(list);
        }

        public void commandAction(Command c, Displayable d) {
                TestSupport.log("list-cmd=" + c.getLabel() + " selected=" + list.getSelectedIndex());
                if (c == quit) {
                        Native.quit();
                }
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
