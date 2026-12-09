package javax.microedition.lcdui;

public class Spacer extends Item {
        private int minWidth;
        private int minHeight;

        public Spacer(int minWidth, int minHeight) {
                this.minWidth = minWidth;
                this.minHeight = minHeight;
        }

        public void setMinimumSize(int minWidth, int minHeight) {
                this.minWidth = minWidth;
                this.minHeight = minHeight;
        }

        public int getMinimumWidth() {
                return minWidth;
        }

        public int getMinimumHeight() {
                return minHeight;
        }

        boolean isFocusable() {
                return false;
        }

        int getHeight(Graphics g, int width) {
                return minHeight;
        }

        void paint(Graphics g, int x, int y, int width, boolean focused) {
        }
}
