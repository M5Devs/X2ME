package javax.microedition.lcdui;

import java.util.Vector;

public class ChoiceGroup extends Item implements Choice {
        private static final class Entry {
                String text;
                Image image;
                boolean selected;
                Font font;
        }

        private final int choiceType;
        private final Vector entries = new Vector();
        private int focusIndex;
        private int fitPolicy = TEXT_WRAP_DEFAULT;

        public ChoiceGroup(String label, int choiceType) {
                setLabel(label);
                if (choiceType != EXCLUSIVE && choiceType != MULTIPLE && choiceType != POPUP) {
                        throw new IllegalArgumentException();
                }
                this.choiceType = choiceType;
        }

        public ChoiceGroup(String label, int choiceType, String[] stringElements, Image[] imageElements) {
                this(label, choiceType);
                if (stringElements == null) {
                        throw new NullPointerException();
                }
                for (int i = 0; i < stringElements.length; i++) {
                        append(stringElements[i], imageElements != null && i < imageElements.length ? imageElements[i] : null);
                }
        }

        public int getType() {
                return choiceType;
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
                if (choiceType != MULTIPLE) {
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
                        if (choiceType != MULTIPLE) {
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

        boolean handleKey(int keyCode) {
                if (entries.isEmpty()) {
                        return false;
                }
                if (keyCode == Canvas.KEY_UP) {
                        focusIndex = (focusIndex + entries.size() - 1) % entries.size();
                        return true;
                }
                if (keyCode == Canvas.KEY_DOWN) {
                        focusIndex = (focusIndex + 1) % entries.size();
                        return true;
                }
                if (keyCode == Canvas.KEY_FIRE || keyCode == Canvas.KEY_LEFT || keyCode == Canvas.KEY_RIGHT) {
                        Entry entry = (Entry) entries.elementAt(focusIndex);
                        if (choiceType == MULTIPLE) {
                                entry.selected = !entry.selected;
                        } else {
                                for (int i = 0; i < entries.size(); i++) {
                                        ((Entry) entries.elementAt(i)).selected = i == focusIndex;
                                }
                        }
                        notifyStateChanged();
                        return true;
                }
                return false;
        }

        int getHeight(Graphics g, int width) {
                return labelHeight(g) + Math.max(1, entries.size()) * 16 + 2;
        }

        void paint(Graphics g, int x, int y, int width, boolean focused) {
                paintLabel(g, x, y, width);
                int ty = y + labelHeight(g) + 1;
                g.setFont(Font.getDefaultFont());
                for (int i = 0; i < entries.size(); i++) {
                        Entry entry = (Entry) entries.elementAt(i);
                        int rowY = ty + i * 16;
                        if (focused && i == focusIndex) {
                                g.setColor(Ui.HIGHLIGHT);
                                g.fillRect(x, rowY, width, 16);
                                g.setColor(Ui.HIGHLIGHT_FG);
                        } else {
                                g.setColor(Ui.TEXT);
                        }
                        if (choiceType == MULTIPLE) {
                                g.drawRect(x + 2, rowY + 3, 9, 9);
                                if (entry.selected) {
                                        g.fillRect(x + 4, rowY + 5, 5, 5);
                                }
                        } else {
                                g.drawArc(x + 2, rowY + 3, 10, 10, 0, 360);
                                if (entry.selected) {
                                        g.fillArc(x + 5, rowY + 6, 4, 4, 0, 360);
                                }
                        }
                        int tx = x + 16;
                        if (entry.image != null) {
                                g.drawImage(entry.image, tx, rowY, Graphics.LEFT | Graphics.TOP);
                                tx += entry.image.getWidth() + 2;
                        }
                        g.drawString(Ui.ellipsize(g, entry.text == null ? "" : entry.text, x + width - tx),
                                        tx, rowY + 8, Graphics.LEFT | Graphics.VCENTER);
                }
        }
}
