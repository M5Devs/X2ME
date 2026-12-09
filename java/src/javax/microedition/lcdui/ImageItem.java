package javax.microedition.lcdui;

public class ImageItem extends Item {
        public static final int LAYOUT_DEFAULT = 0;
        public static final int LAYOUT_LEFT = 1;
        public static final int LAYOUT_RIGHT = 2;
        public static final int LAYOUT_CENTER = 3;
        public static final int LAYOUT_NEWLINE_BEFORE = 0x100;
        public static final int LAYOUT_NEWLINE_AFTER = 0x200;

        private Image image;
        private String altText;
        private int layout;

        public ImageItem(String label, Image image, int layout, String altText) {
                setLabel(label);
                this.image = image;
                this.layout = layout;
                this.altText = altText;
        }

        public Image getImage() {
                return image;
        }

        public void setImage(Image image) {
                this.image = image;
                notifyStateChanged();
        }

        public String getAltText() {
                return altText;
        }

        public void setAltText(String altText) {
                this.altText = altText;
        }

        public int getLayout() {
                return layout;
        }

        public void setLayout(int layout) {
                this.layout = layout;
        }

        int getHeight(Graphics g, int width) {
                int imageHeight = image != null ? image.getHeight() : g.getFont().getHeight();
                return labelHeight(g) + imageHeight + 4;
        }

        void paint(Graphics g, int x, int y, int width, boolean focused) {
                paintLabel(g, x, y, width);
                int ty = y + labelHeight(g) + 2;
                if (image != null) {
                        int ix = x;
                        int mode = layout & 3;
                        if (mode == LAYOUT_CENTER) {
                                ix = x + (width - image.getWidth()) / 2;
                        } else if (mode == LAYOUT_RIGHT) {
                                ix = x + width - image.getWidth();
                        }
                        g.drawImage(image, ix, ty, Graphics.LEFT | Graphics.TOP);
                } else {
                        g.setColor(Ui.MUTED);
                        g.drawString(altText == null ? "[image]" : altText, x, ty, Graphics.LEFT | Graphics.TOP);
                }
        }
}
