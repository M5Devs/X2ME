package javax.microedition.lcdui;

import java.util.Vector;

public class List extends Screen implements Choice {
        public static final Command SELECT_COMMAND = new Command("", Command.SCREEN, 0);

        private static final class Entry {
                String text;
                Image image;
                boolean selected;
                Font font;
        }

        private final int listType;
        private final Vector entries = new Vector();
        private int focusIndex;
        private int scroll;
        private Command selectCommand = SELECT_COMMAND;
        private int fitPolicy = TEXT_WRAP_DEFAULT;

        public List(String title, int listType) {
                setTitle(title);
                if (listType != EXCLUSIVE && listType != MULTIPLE && listType != IMPLICIT) {
                        throw new IllegalArgumentException();
                }
                this.listType = listType;
        }

        public List(String title, int listType, String[] stringElements, Image[] imageElements) {
                this(title, listType);
                if (stringElements == null) {
                        throw new NullPointerException();
                }
                for (int i = 0; i < stringElements.length; i++) {
                        append(stringElements[i], imageElements != null && i < imageElements.length ? imageElements[i] : null);
                }
        }

        public int getType() {
                return listType;
        }

        public String getLabel() {
                return getTitle();
        }

        public void setLabel(String label) {
                setTitle(label);
        }

        public int append(String stringPart, Image imagePart) {
                Entry entry = new Entry();
                entry.text = stringPart;
                entry.image = imagePart;
                entries.addElement(entry);
                return entries.size() - 1;
        }

        public void insert(int elementNum, String stringPart, Image imagePart) {
                Entry entry = new Entry();
                entry.text = stringPart;
                entry.image = imagePart;
                entries.insertElementAt(entry, elementNum);
        }

        public void delete(int elementNum) {
                entries.removeElementAt(elementNum);
                if (focusIndex >= entries.size()) {
                        focusIndex = Math.max(0, entries.size() - 1);
                }
        }

        public void deleteAll() {
                entries.removeAllElements();
                focusIndex = 0;
                scroll = 0;
        }

        public void set(int elementNum, String stringPart, Image imagePart) {
                Entry entry = (Entry) entries.elementAt(elementNum);
                entry.text = stringPart;
                entry.image = imagePart;
        }

        public boolean isSelected(int elementNum) {
                return ((Entry) entries.elementAt(elementNum)).selected;
        }

        public int getSelectedIndex() {
                for (int i = 0; i < entries.size(); i++) {
                        if (((Entry) entries.elementAt(i)).selected) {
                                return i;
                        }
                }
                return -1;
        }

        public int getSelectedFlags(boolean[] selectedArray_return) {
                if (selectedArray_return == null || selectedArray_return.length < entries.size()) {
                        throw new IllegalArgumentException();
                }
                int count = 0;
                for (int i = 0; i < entries.size(); i++) {
                        selectedArray_return[i] = ((Entry) entries.elementAt(i)).selected;
                        if (selectedArray_return[i]) {
                                count++;
                        }
                }
                return count;
        }

        public void setSelectedIndex(int elementNum, boolean selected) {
                if (listType != MULTIPLE) {
                        for (int i = 0; i < entries.size(); i++) {
                                ((Entry) entries.elementAt(i)).selected = selected && i == elementNum;
                        }
                } else {
                        ((Entry) entries.elementAt(elementNum)).selected = selected;
                }
        }

        public void setSelectedFlags(boolean[] selectedArray) {
                if (selectedArray == null || selectedArray.length < entries.size()) {
                        throw new IllegalArgumentException();
                }
                boolean found = false;
                for (int i = 0; i < entries.size(); i++) {
                        boolean value = selectedArray[i];
                        if (listType != MULTIPLE) {
                                value = value && !found;
                                found |= value;
                        }
                        ((Entry) entries.elementAt(i)).selected = value;
                }
        }

        public int size() {
                return entries.size();
        }

        public String getString(int elementNum) {
                return ((Entry) entries.elementAt(elementNum)).text;
        }

        public Image getImage(int elementNum) {
                return ((Entry) entries.elementAt(elementNum)).image;
        }

        public void setFont(int elementNum, Font font) {
                ((Entry) entries.elementAt(elementNum)).font = font;
        }

        public Font getFont(int elementNum) {
                Font font = ((Entry) entries.elementAt(elementNum)).font;
                return font != null ? font : Font.getDefaultFont();
        }

        public void setFitPolicy(int fitPolicy) {
                this.fitPolicy = fitPolicy;
        }

        public int getFitPolicy() {
                return fitPolicy;
        }

        public void setSelectCommand(Command command) {
                selectCommand = command == null ? SELECT_COMMAND : command;
        }

        public Command getSelectCommand() {
                return selectCommand;
        }

        void paint(Graphics g) {
                Ui.drawBackground(g, this);
                int top = Ui.contentTop(this);
                int bottom = Ui.contentBottom(this);
                int row = 20;
                int visible = Math.max(1, (bottom - top) / row);
                if (focusIndex < scroll) {
                        scroll = focusIndex;
                } else if (focusIndex >= scroll + visible) {
                        scroll = focusIndex - visible + 1;
                }
                g.setFont(Font.getDefaultFont());
                for (int i = scroll; i < entries.size() && i < scroll + visible; i++) {
                        Entry entry = (Entry) entries.elementAt(i);
                        int y = top + (i - scroll) * row;
                        boolean active = i == focusIndex || (listType == IMPLICIT && entry.selected);
                        if (active) {
                                g.setColor(Ui.HIGHLIGHT);
                                g.fillRect(0, y, x2me.port.Screen.getWidth(), row);
                                g.setColor(Ui.HIGHLIGHT_FG);
                        } else {
                                g.setColor(Ui.TEXT);
                        }
                        int x = 4;
                        if (listType == MULTIPLE) {
                                g.drawRect(x, y + 5, 9, 9);
                                if (entry.selected) {
                                        g.fillRect(x + 2, y + 7, 5, 5);
                                }
                                x += 14;
                        } else if (listType == EXCLUSIVE) {
                                g.drawArc(x, y + 5, 10, 10, 0, 360);
                                if (entry.selected) {
                                        g.fillArc(x + 3, y + 8, 4, 4, 0, 360);
                                }
                                x += 14;
                        }
                        if (entry.image != null) {
                                g.drawImage(entry.image, x, y + 2, Graphics.LEFT | Graphics.TOP);
                                x += entry.image.getWidth() + 4;
                        }
                        g.drawString(Ui.ellipsize(g, entry.text == null ? "" : entry.text,
                                        x2me.port.Screen.getWidth() - x - 4), x, y + row / 2,
                                        Graphics.LEFT | Graphics.VCENTER);
                }
        }

        boolean handleKeyEvent(int type, int keyCode) {
                if (entries.isEmpty()) {
                        return false;
                }
                if (keyCode == Canvas.KEY_UP) {
                        focusIndex = (focusIndex + entries.size() - 1) % entries.size();
                        if (listType == IMPLICIT) {
                                setSelectedIndex(focusIndex, true);
                        }
                        return true;
                }
                if (keyCode == Canvas.KEY_DOWN) {
                        focusIndex = (focusIndex + 1) % entries.size();
                        if (listType == IMPLICIT) {
                                setSelectedIndex(focusIndex, true);
                        }
                        return true;
                }
                if (keyCode == Canvas.KEY_FIRE) {
                        if (listType == MULTIPLE) {
                                Entry entry = (Entry) entries.elementAt(focusIndex);
                                entry.selected = !entry.selected;
                        } else {
                                setSelectedIndex(focusIndex, true);
                        }
                        fireSelect();
                        return true;
                }
                return false;
        }

        private void fireSelect() {
                CommandListener listener = getCommandListener();
                if (listener != null && selectCommand != null) {
                        try {
                                listener.commandAction(selectCommand, this);
                        } catch (Throwable t) {
                                x2me.port.Native.log("[ui] command failed: " + t);
                        }
                }
        }
}
