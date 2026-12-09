package javax.microedition.lcdui;

public class StringItem extends Item {
        private String text;
        private Font font = Font.getDefaultFont();
        private int appearanceMode = PLAIN;

        public StringItem(String label, String text) {
                this(label, text, PLAIN);
        }

        public StringItem(String label, String text, int appearanceMode) {
                setLabel(label);
                this.text = text;
                this.appearanceMode = appearanceMode;
        }

        public String getText() {
                return text;
        }

        public void setText(String text) {
                this.text = text;
                notifyStateChanged();
        }

        public Font getFont() {
                return font;
        }

        public void setFont(Font font) {
                if (font == null) {
                        throw new NullPointerException();
                }
                this.font = font;
        }

        public int getAppearanceMode() {
                return appearanceMode;
        }

        public void setAppearanceMode(int mode) {
                appearanceMode = mode;
        }

        int getHeight(Graphics g, int width) {
                g.setFont(font);
                return labelHeight(g) + Ui.wrappedHeight(g, text == null ? "" : text, width) + 4;
        }

        void paint(Graphics g, int x, int y, int width, boolean focused) {
                paintLabel(g, x, y, width);
                int ty = y + labelHeight(g);
                g.setFont(font);
                g.setColor(Ui.TEXT);
                int height = Ui.drawWrapped(g, text == null ? "" : text, x, ty + 2, width, 0);
                if (appearanceMode == HYPERLINK) {
                        g.drawLine(x, ty + height + 1, x + Math.min(width, font.stringWidth(text == null ? "" : text)),
                                        ty + height + 1);
                } else if (appearanceMode == BUTTON) {
                        g.setColor(Ui.BORDER);
                        g.drawRect(x, ty + 1, width - 1, height + 3);
                }
        }
}
