package javax.microedition.lcdui;

public class TextBox extends Screen {
        private String text;
        private int maxSize;
        private int constraints;
        private int caret;
        private String initialInputMode;

        public TextBox(String title, String text, int maxSize, int constraints) {
                setTitle(title);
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

        public int getChars(char[] data) {
                if (data == null || data.length < text.length()) {
                        throw new IllegalArgumentException();
                }
                text.getChars(0, text.length(), data, 0);
                return text.length();
        }

        public void setChars(char[] data, int offset, int length) {
                if (data == null) {
                        throw new NullPointerException();
                }
                if (offset < 0 || length < 0 || offset + length > data.length) {
                        throw new IllegalArgumentException();
                }
                setString(new String(data, offset, length));
        }

        void paint(Graphics g) {
                Ui.drawBackground(g, this);
                int top = Ui.contentTop(this) + 4;
                int bottom = Ui.contentBottom(this) - 4;
                g.setColor(Ui.BORDER);
                g.drawRect(4, top, x2me.port.Screen.getWidth() - 9, bottom - top - 1);
                g.setColor(Ui.FIELD_BG);
                g.fillRect(5, top + 1, x2me.port.Screen.getWidth() - 11, bottom - top - 3);
                g.setColor(Ui.TEXT);
                g.setFont(Font.getDefaultFont());
                String shown = (constraints & TextField.PASSWORD) != 0 ? mask(text.length()) : text;
                String[] lines = Ui.wrap(g, shown, x2me.port.Screen.getWidth() - 14);
                int lineHeight = g.getFont().getHeight();
                int maxLines = Math.max(1, (bottom - top - 6) / lineHeight);
                int first = Math.max(0, lines.length - maxLines);
                for (int i = first; i < lines.length; i++) {
                        g.drawString(lines[i], 8, top + 3 + (i - first) * lineHeight,
                                        Graphics.LEFT | Graphics.TOP);
                }
                if ((constraints & TextField.UNEDITABLE) == 0) {
                        int caretLine = lines.length - 1;
                        int lineY = top + 3 + Math.max(0, caretLine - first) * lineHeight;
                        String prefix = caretLine >= 0 && caretLine < lines.length
                                        ? lines[caretLine].substring(0, Math.min(caret, lines[caretLine].length()))
                                        : "";
                        int caretX = 8 + g.getFont().stringWidth(prefix);
                        g.drawLine(caretX, lineY, caretX, lineY + lineHeight - 2);
                }
        }

        boolean handleKeyEvent(int type, int keyCode) {
                if ((constraints & TextField.UNEDITABLE) != 0) {
                        return false;
                }
                if (keyCode == Canvas.KEY_FIRE) {
                        insert(" ", caret);
                        return true;
                }
                if (keyCode == Canvas.KEY_CLEAR || keyCode == 8) {
                        if (caret > 0) {
                                delete(caret - 1, 1);
                        }
                        return true;
                }
                if (keyCode == Canvas.KEY_LEFT) {
                        caret = Math.max(0, caret - 1);
                        return true;
                }
                if (keyCode == Canvas.KEY_RIGHT) {
                        caret = Math.min(text.length(), caret + 1);
                        return true;
                }
                if (keyCode >= 32 && keyCode < 127) {
                        insert(String.valueOf((char) keyCode), caret);
                        return true;
                }
                return false;
        }

        private static String mask(int count) {
                StringBuffer buffer = new StringBuffer(count);
                for (int i = 0; i < count; i++) {
                        buffer.append('*');
                }
                return buffer.toString();
        }
}
