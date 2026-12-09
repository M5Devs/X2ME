package javax.microedition.lcdui;

import java.util.Vector;

public class Form extends Screen {
        static Form currentForm;

        private final Vector items = new Vector();
        private int focusIndex;
        private int scroll;
        private TextField editingItem;
        private ItemStateListener itemStateListener;

        public Form(String title) {
                setTitle(title);
        }

        public Form(String title, Item[] items) {
                this(title);
                if (items != null) {
                        for (int i = 0; i < items.length; i++) {
                                append(items[i]);
                        }
                }
        }

        public int append(Item item) {
                if (item == null) {
                        throw new NullPointerException();
                }
                item.setOwner(this);
                items.addElement(item);
                return items.size() - 1;
        }

        public int append(String text) {
                return append(new StringItem(null, text));
        }

        public int append(Image image) {
                return append(new ImageItem(null, image, ImageItem.LAYOUT_DEFAULT, null));
        }

        public void insert(int index, Item item) {
                item.setOwner(this);
                items.insertElementAt(item, index);
        }

        public void delete(int index) {
                items.removeElementAt(index);
                if (focusIndex >= items.size()) {
                        focusIndex = Math.max(0, items.size() - 1);
                }
        }

        public void deleteAll() {
                items.removeAllElements();
                focusIndex = 0;
                scroll = 0;
        }

        public int size() {
                return items.size();
        }

        public Item get(int index) {
                return (Item) items.elementAt(index);
        }

        public void set(int index, Item item) {
                item.setOwner(this);
                items.setElementAt(item, index);
        }

        public void setItemStateListener(ItemStateListener listener) {
                itemStateListener = listener;
        }

        void itemStateChanged(Item item) {
                if (itemStateListener != null) {
                        itemStateListener.itemStateChanged(item);
                }
        }

        void paint(Graphics g) {
                currentForm = this;
                Ui.drawBackground(g, this);
                int width = x2me.port.Screen.getWidth() - 8;
                int top = Ui.contentTop(this) + 2;
                int bottom = Ui.contentBottom(this) - 2;
                int y = top - scroll;
                g.setFont(Font.getDefaultFont());
                for (int i = 0; i < items.size(); i++) {
                        Item item = (Item) items.elementAt(i);
                        int height = item.getHeight(g, width);
                        if (y + height >= top && y <= bottom) {
                                boolean focused = i == focusIndex && editingItem == null;
                                if (focused) {
                                        g.setColor(0xFFC0D0F0);
                                        g.fillRect(2, Math.max(top, y), x2me.port.Screen.getWidth() - 4, height);
                                }
                                item.paint(g, 4, y, width, focused);
                                if (focused) {
                                        g.setColor(Ui.HIGHLIGHT);
                                        g.drawRect(2, Math.max(top, y), x2me.port.Screen.getWidth() - 5, height - 1);
                                }
                        }
                        y += height + 2;
                }
                currentForm = null;
        }

        boolean handleKeyEvent(int type, int keyCode) {
                if (items.isEmpty()) {
                        return false;
                }
                if (editingItem != null) {
                        return handleEditing(keyCode);
                }
                Item focused = (Item) items.elementAt(focusIndex);
                if (keyCode == Canvas.KEY_UP) {
                        moveFocus(-1);
                        return true;
                }
                if (keyCode == Canvas.KEY_DOWN) {
                        moveFocus(1);
                        return true;
                }
                if (focused instanceof Gauge && ((Gauge) focused).handleKey(keyCode)) {
                        return true;
                }
                if (focused instanceof ChoiceGroup && ((ChoiceGroup) focused).handleKey(keyCode)) {
                        return true;
                }
                if (keyCode == Canvas.KEY_FIRE) {
                        if (focused instanceof TextField && ((TextField) focused).isEditable()) {
                                editingItem = (TextField) focused;
                                return true;
                        }
                        Command command = focused.getDefaultCommand();
                        if (command != null && focused.getItemCommandListener() != null) {
                                focused.getItemCommandListener().commandAction(command, focused);
                                return true;
                        }
                }
                if (keyCode >= 32 && keyCode < 127 && focused instanceof TextField) {
                        TextField field = (TextField) focused;
                        if (field.isEditable() && field.size() < field.getMaxSize()) {
                                editingItem = field;
                                field.insert(String.valueOf((char) keyCode), field.getCaretPosition());
                                return true;
                        }
                }
                return false;
        }

        private boolean handleEditing(int keyCode) {
                TextField field = editingItem;
                if (keyCode == Canvas.KEY_FIRE) {
                        field.insert(" ", field.getCaretPosition());
                        return true;
                }
                if (keyCode == Canvas.KEY_CLEAR || keyCode == 8) {
                        int caret = field.getCaretPosition();
                        if (caret > 0) {
                                field.delete(caret - 1, 1);
                        }
                        return true;
                }
                if (keyCode == Canvas.KEY_LEFT) {
                        field.setCaretPosition(field.getCaretPosition() - 1);
                        return true;
                }
                if (keyCode == Canvas.KEY_RIGHT) {
                        field.setCaretPosition(field.getCaretPosition() + 1);
                        return true;
                }
                if (keyCode == Canvas.KEY_UP || keyCode == Canvas.KEY_DOWN) {
                        editingItem = null;
                        moveFocus(keyCode == Canvas.KEY_UP ? -1 : 1);
                        return true;
                }
                if (keyCode >= 32 && keyCode < 127 && field.size() < field.getMaxSize()) {
                        field.insert(String.valueOf((char) keyCode), field.getCaretPosition());
                        return true;
                }
                return false;
        }

        private void moveFocus(int delta) {
                int index = focusIndex;
                for (int i = 0; i < items.size(); i++) {
                        index = (index + delta + items.size()) % items.size();
                        if (((Item) items.elementAt(index)).isFocusable()) {
                                focusIndex = index;
                                ensureVisible();
                                return;
                        }
                }
        }

        private void ensureVisible() {
                int top = Ui.contentTop(this) + 2;
                int bottom = Ui.contentBottom(this) - 2;
                Graphics g = new Graphics(x2me.port.Screen.getPixels(), x2me.port.Screen.getWidth(), x2me.port.Screen.getHeight());
                int y = top;
                for (int i = 0; i < focusIndex; i++) {
                        y += ((Item) items.elementAt(i)).getHeight(g, x2me.port.Screen.getWidth() - 8) + 2;
                }
                int height = ((Item) items.elementAt(focusIndex)).getHeight(g, x2me.port.Screen.getWidth() - 8);
                if (y < top + scroll) {
                        scroll = y - top;
                } else if (y + height > bottom + scroll) {
                        scroll = y + height - bottom;
                }
                if (scroll < 0) {
                        scroll = 0;
                }
        }
}
