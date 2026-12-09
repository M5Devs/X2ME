package javax.microedition.lcdui;

public class TextField extends Item {
        public static final int ANY = 0;
        public static final int EMAILADDR = 1;
        public static final int NUMERIC = 2;
        public static final int PHONENUMBER = 3;
        public static final int URL = 4;
        public static final int DECIMAL = 5;
        public static final int PASSWORD = 0x10000;
        public static final int UNEDITABLE = 0x20000;
        public static final int SENSITIVE = 0x40000;
        public static final int NON_PREDICTIVE = 0x80000;
        public static final int INITIAL_CAPS_WORD = 0x100000;
        public static final int INITIAL_CAPS_SENTENCE = 0x200000;

        private String text;
        private int maxSize;
        private int constraints;
        private int caret;
        private String initialInputMode;

        public TextField(String label, String text, int maxSize, int constraints) {
                setLabel(label);
                if (maxSize < 0) {
                        throw new IllegalArgumentException();
                }
                this.maxSize = maxSize;
                this.constraints = constraints;
                setString(text == null ? "" : text);
        }

        public String getString() {
                return text;
        }

        public void setString(String text) {
                if (text == null) {
                        throw new NullPointerException();
                }
                if (text.length() > maxSize) {
                        text = text.substring(0, maxSize);
                }
                this.text = text;
                caret = text.length();
        }

        public int size() {
                return text.length();
        }

        public int getMaxSize() {
                return maxSize;
        }

        public int setMaxSize(int maxSize) {
                if (maxSize < 0) {
                        throw new IllegalArgumentException();
                }
                this.maxSize = maxSize;
                if (text.length() > maxSize) {
                        text = text.substring(0, maxSize);
                }
                return maxSize;
        }

        public int getConstraints() {
                return constraints;
        }

        public void setConstraints(int constraints) {
                this.constraints = constraints;
        }

        public void setInitialInputMode(String mode) {
                initialInputMode = mode;
        }

        public void insert(String src, int position) {
                if (src == null) {
                        throw new NullPointerException();
                }
                if (position < 0 || position > text.length()) {
                        throw new IllegalArgumentException();
                }
                int room = maxSize - text.length();
                if (src.length() > room) {
                        src = src.substring(0, Math.max(0, room));
                }
                text = text.substring(0, position) + src + text.substring(position);
                caret = position + src.length();
        }

        public void delete(int offset, int length) {
                if (offset < 0 || length < 0 || offset + length > text.length()) {
                        throw new IllegalArgumentException();
                }
                text = text.substring(0, offset) + text.substring(offset + length);
                caret = offset;
        }

        public int getCaretPosition() {
                return caret;
        }

        public void setCaretPosition(int position) {
                caret = Math.max(0, Math.min(text.length(), position));
        }

        String getInitialInputMode() {
                return initialInputMode;
        }

        boolean isEditable() {
                return (constraints & UNEDITABLE) == 0;
        }

        int getHeight(Graphics g, int width) {
                return labelHeight(g) + 18;
        }

        void paint(Graphics g, int x, int y, int width, boolean focused) {
                paintLabel(g, x, y, width);
                int ty = y + labelHeight(g);
                g.setColor(focused ? Ui.HIGHLIGHT : Ui.BORDER);
                g.drawRect(x, ty, width - 1, 16);
                g.setColor(Ui.FIELD_BG);
                g.fillRect(x + 1, ty + 1, width - 2, 14);
                String shown = (constraints & PASSWORD) != 0 ? repeat(text.length()) : text;
                g.setColor(Ui.TEXT);
                int textX = x + 3;
                int available = width - 8;
                int start = 0;
                while (start < shown.length() && g.getFont().stringWidth(shown.substring(start)) > available) {
                        start++;
                }
                g.drawString(shown.substring(start), textX, ty + 2, Graphics.LEFT | Graphics.TOP);
                if (focused && isEditable()) {
                        int caretX = textX + g.getFont().stringWidth(shown.substring(start, caret));
                        g.setColor(Ui.TEXT);
                        g.drawLine(caretX, ty + 2, caretX, ty + 13);
                }
        }

        private static String repeat(int count) {
                StringBuffer buffer = new StringBuffer(count);
                for (int i = 0; i < count; i++) {
                        buffer.append('*');
                }
                return buffer.toString();
        }
}
