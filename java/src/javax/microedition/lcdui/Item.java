/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2017-2020 Nikita Shakarun
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * MODIFIED FOR X2ME: Android View state replaced by portable layout fields.
 */

package javax.microedition.lcdui;

import java.util.Vector;

public abstract class Item {
        public static final int LAYOUT_DEFAULT = 0x0000;
        public static final int LAYOUT_LEFT = 0x0001;
        public static final int LAYOUT_RIGHT = 0x0002;
        public static final int LAYOUT_CENTER = 0x0003;
        public static final int LAYOUT_TOP = 0x0010;
        public static final int LAYOUT_BOTTOM = 0x0020;
        public static final int LAYOUT_VCENTER = 0x0030;
        public static final int LAYOUT_NEWLINE_BEFORE = 0x0100;
        public static final int LAYOUT_NEWLINE_AFTER = 0x0200;
        public static final int LAYOUT_SHRINK = 0x0400;
        public static final int LAYOUT_EXPAND = 0x0800;
        public static final int LAYOUT_VSHRINK = 0x1000;
        public static final int LAYOUT_VEXPAND = 0x2000;
        public static final int LAYOUT_2 = 0x4000;

        public static final int PLAIN = 0;
        public static final int HYPERLINK = 1;
        public static final int BUTTON = 2;

        private String label;
        private int layout = LAYOUT_DEFAULT;
        private int preferredWidth = -1;
        private int preferredHeight = -1;
        private boolean enabled = true;
        private Command defaultCommand;
        private ItemCommandListener itemCommandListener;
        private final Vector commands = new Vector();
        private Form owner;

        public String getLabel() {
                return label;
        }

        public void setLabel(String label) {
                this.label = label;
        }

        public int getLayout() {
                return layout;
        }

        public void setLayout(int layout) {
                this.layout = layout;
        }

        public int getMinimumWidth() {
                return 0;
        }

        public int getMinimumHeight() {
                return 0;
        }

        public void setPreferredSize(int width, int height) {
                preferredWidth = width;
                preferredHeight = height;
        }

        public int getPreferredWidth() {
                return preferredWidth;
        }

        public int getPreferredHeight() {
                return preferredHeight;
        }

        public void notifyStateChanged() {
                Form form = owner != null ? owner : Form.currentForm;
                if (form != null) {
                        form.itemStateChanged(this);
                }
        }

        void setOwner(Form form) {
                owner = form;
        }

        public int getAppearanceMode() {
                return PLAIN;
        }

        public void addCommand(Command cmd) {
                if (cmd == null) {
                        throw new NullPointerException();
                }
                if (!commands.contains(cmd)) {
                        commands.addElement(cmd);
                }
        }

        public void removeCommand(Command cmd) {
                commands.removeElement(cmd);
        }

        public void setDefaultCommand(Command cmd) {
                defaultCommand = cmd;
        }

        public Command getDefaultCommand() {
                return defaultCommand;
        }

        public void setItemCommandListener(ItemCommandListener listener) {
                itemCommandListener = listener;
        }

        public ItemCommandListener getItemCommandListener() {
                return itemCommandListener;
        }

        public void setEnabled(boolean enabled) {
                this.enabled = enabled;
        }

        public boolean isEnabled() {
                return enabled;
        }

        boolean isFocusable() {
                return true;
        }

        abstract int getHeight(Graphics g, int width);

        abstract void paint(Graphics g, int x, int y, int width, boolean focused);

        void paintLabel(Graphics g, int x, int y, int width) {
                if (label != null && label.length() > 0) {
                        g.setColor(Ui.TEXT);
                        g.setFont(Font.getDefaultFont());
                        g.drawString(Ui.ellipsize(g, label, width), x, y, Graphics.LEFT | Graphics.TOP);
                }
        }

        int labelHeight(Graphics g) {
                return label != null && label.length() > 0 ? g.getFont().getHeight() : 0;
        }
}
