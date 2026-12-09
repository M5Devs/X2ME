package test;

import java.util.Enumeration;

import javax.microedition.io.Connector;
import javax.microedition.io.file.FileConnection;
import javax.microedition.io.file.FileSystemRegistry;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.midlet.MIDlet;

public class FileMidlet extends MIDlet {
        private final class ResultCanvas extends Canvas {
                protected void paint(Graphics g) {
                        g.setColor(0xFF000000);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        g.setColor(0xFFFFFFFF);
                        g.drawString("FileConnection", 4, 4, Graphics.LEFT | Graphics.TOP);
                }
        }

        public void startApp() {
                try {
                        FileConnection fc = (FileConnection) Connector.open("file:///save/test.txt",
                                        Connector.READ_WRITE);
                        if (fc.exists()) {
                                fc.delete();
                        }
                        fc.create();
                        java.io.DataOutputStream out = fc.openDataOutputStream();
                        out.writeUTF("hello-x2me-file");
                        out.close();
                        TestSupport.log("file-size=" + fc.fileSize());
                        java.io.DataInputStream in = fc.openDataInputStream();
                        String value = in.readUTF();
                        in.close();
                        TestSupport.log("file-read=" + value);
                        fc.close();
                        FileConnection dir = (FileConnection) Connector.open("file:///save/",
                                        Connector.READ);
                        int before = 0;
                        Enumeration list = dir.list("*.txt", false);
                        while (list.hasMoreElements()) {
                                String name = (String) list.nextElement();
                                TestSupport.log("file-list=" + name);
                                before++;
                        }
                        dir.close();
                        TestSupport.log("file-list-count=" + before);
                        Enumeration roots = FileSystemRegistry.listRoots();
                        TestSupport.log("file-root=" + (roots.hasMoreElements() ? roots.nextElement() : "none"));
                        TestSupport.log("file=ok");
                } catch (Throwable t) {
                        TestSupport.log("file-error=" + t);
                }
                Display.getDisplay(this).setCurrent(new ResultCanvas());
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
