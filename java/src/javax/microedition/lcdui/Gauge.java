package javax.microedition.lcdui;

public class Gauge extends Item {
        private final boolean interactive;
        private int maxValue;
        private int value;

        public Gauge(String label, boolean interactive, int maxValue, int initialValue) {
                setLabel(label);
                if (maxValue < 0) {
                        throw new IllegalArgumentException();
                }
                this.interactive = interactive;
                this.maxValue = maxValue;
                setValue(initialValue);
        }

        public boolean isInteractive() {
                return interactive;
        }

        public int getMaxValue() {
                return maxValue;
        }

        public void setMaxValue(int maxValue) {
                if (maxValue < 0) {
                        throw new IllegalArgumentException();
                }
                this.maxValue = maxValue;
                if (value > maxValue) {
                        value = maxValue;
                }
                notifyStateChanged();
        }

        public int getValue() {
                return value;
        }

        public void setValue(int value) {
                if (value < 0) {
                        value = 0;
                }
                if (maxValue > 0 && value > maxValue) {
                        value = maxValue;
                }
                this.value = value;
        }

        boolean handleKey(int keyCode) {
                if (!interactive) {
                        return false;
                }
                int old = value;
                if (keyCode == Canvas.KEY_LEFT) {
                        value = Math.max(0, value - Math.max(1, maxValue / 20));
                } else if (keyCode == Canvas.KEY_RIGHT) {
                        value = Math.min(maxValue, value + Math.max(1, maxValue / 20));
                } else if (keyCode == Canvas.KEY_FIRE) {
                        value = maxValue == 0 ? 0 : (value + Math.max(1, maxValue / 10)) % (maxValue + 1);
                } else {
                        return false;
                }
                if (old != value) {
                        notifyStateChanged();
                }
                return true;
        }

        int getHeight(Graphics g, int width) {
                return labelHeight(g) + 16;
        }

        void paint(Graphics g, int x, int y, int width, boolean focused) {
                paintLabel(g, x, y, width);
                int ty = y + labelHeight(g) + 2;
                g.setColor(Ui.BORDER);
                g.drawRect(x, ty, width - 1, 11);
                if (maxValue > 0) {
                        int fill = (width - 4) * value / maxValue;
                        g.setColor(focused ? Ui.HIGHLIGHT : 0xFF4080C0);
                        g.fillRect(x + 2, ty + 2, fill, 7);
                }
                g.setColor(Ui.TEXT);
                g.drawString(String.valueOf(value), x + width - 2, ty + 1,
                                Graphics.RIGHT | Graphics.TOP);
        }
}
