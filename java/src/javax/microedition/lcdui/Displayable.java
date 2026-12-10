/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2017-2020 Nikita Shakarun
 * Copyright 2019-2023 Yury Kharchenko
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
 * MODIFIED FOR X2ME: stripped Android View/command-bar integration. Commands,
 * ticker and fullscreen state are portable and painted by the SDL2 host.
 */

package javax.microedition.lcdui;

import java.util.Vector;

public abstract class Displayable {
        private String title;
        private Ticker ticker;
        private CommandListener commandListener;
        private final Vector commands = new Vector();
        boolean fullScreen;

        public void setTitle(String title) {
                this.title = title;
        }

        public String getTitle() {
                return title;
        }

        public boolean isShown() {
                Display d = Display.getDisplay(null);
                return d != null && d.getCurrent() == this;
        }

        public void addCommand(Command cmd) {
                if (cmd == null) {
                        throw new NullPointerException();
                }
                if (commands.contains(cmd)) {
                        return;
                }
                int index = 0;
                while (index < commands.size()) {
                        Command other = (Command) commands.elementAt(index);
                        if (other.getPriority() > cmd.getPriority()) {
                                break;
                        }
                        index++;
                }
                commands.insertElementAt(cmd, index);
        }

        public void removeCommand(Command cmd) {
                commands.removeElement(cmd);
        }

        public Command[] getCommands() {
                Command[] result = new Command[commands.size()];
                commands.copyInto(result);
                return result;
        }

        public void setCommandListener(CommandListener listener) {
                this.commandListener = listener;
        }

        CommandListener getCommandListener() {
                return commandListener;
        }

        boolean hasCommands() {
                return !commands.isEmpty();
        }

        public Ticker getTicker() {
                return ticker;
        }

        public void setTicker(Ticker ticker) {
                this.ticker = ticker;
        }

        public int getWidth() {
                return x2me.port.Native.getScreenWidth();
        }

        public int getHeight() {
                return x2me.port.Native.getScreenHeight();
        }

        protected void sizeChanged(int w, int h) {
        }

        /** Internal hook; Canvas forwards it to its public showNotify(). */
        void onShow() {
                sizeChanged(getWidth(), getHeight());
        }

        /** Internal hook; Canvas forwards it to its public hideNotify(). */
        void onHide() {
        }

        abstract void paint(Graphics g);

        /** Returns true when the widget consumed the key event. */
        boolean handleKeyEvent(int type, int keyCode) {
                return false;
        }
}
