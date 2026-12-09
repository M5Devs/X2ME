package javax.microedition.lcdui;

public class Alert extends Screen {
        public static final int FOREVER = -2;

        private AlertType type;
        private String text;
        private Image image;
        private int timeout = FOREVER;

        public Alert(String title) {
                this(title, null, null, null);
        }

        public Alert(String title, String text, Image image, AlertType type) {
                setTitle(title);
                this.text = text;
                this.image = image;
                this.type = type;
        }

        public AlertType getType() {
                return type;
        }

        public void setType(AlertType type) {
                this.type = type;
        }

        public String getString() {
                return text;
        }

        public void setString(String text) {
                this.text = text;
        }

        public Image getImage() {
                return image;
        }

        public void setImage(Image image) {
                this.image = image;
        }

        public void setTimeout(int timeout) {
                this.timeout = timeout;
        }

        public int getTimeout() {
                return timeout;
        }

        void paint(Graphics g) {
                Ui.drawBackground(g, this);
                int top = Ui.contentTop(this) + 6;
                int bottom = Ui.contentBottom(this) - 6;
                g.setFont(Font.getDefaultFont());
                int y = top;
                if (type != null) {
                        String label = type.getName();
                        g.setColor(type == AlertType.ERROR ? 0xFFC00000
                                        : type == AlertType.WARNING ? 0xFFC08000
                                        : type == AlertType.ALARM ? 0xFFA000A0 : Ui.TITLE_BG);
                        g.fillRect(6, y, x2me.port.Screen.getWidth() - 12, 16);
                        g.setColor(0xFFFFFFFF);
                        g.drawString(label, x2me.port.Screen.getWidth() / 2, y + 8,
                                        Graphics.HCENTER | Graphics.VCENTER);
                        y += 20;
                }
                if (image != null) {
                        g.drawImage(image, x2me.port.Screen.getWidth() / 2, y,
                                        Graphics.HCENTER | Graphics.TOP);
                        y += image.getHeight() + 4;
                }
                g.setColor(Ui.TEXT);
                String message = text == null ? "" : text;
                int height = Ui.drawWrapped(g, message, 8, y, x2me.port.Screen.getWidth() - 16, 0);
                y += height + 6;
                if (timeout == FOREVER) {
                        g.setColor(Ui.MUTED);
                        g.drawString("Press FIRE to continue", x2me.port.Screen.getWidth() / 2,
                                        Math.min(bottom, y), Graphics.HCENTER | Graphics.TOP);
                }
        }

        boolean handleKeyEvent(int type, int keyCode) {
                if (keyCode == Canvas.KEY_FIRE) {
                        Display.getDisplay(null).dismissAlert();
                        return true;
                }
                return false;
        }
}
