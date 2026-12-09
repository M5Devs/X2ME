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
 * MODIFIED FOR X2ME: stripped Android View/command-bar integration. Only the
 * portable Displayable surface remains.
 */

package javax.microedition.lcdui;

public abstract class Displayable {
	private String title;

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
	}

	public void removeCommand(Command cmd) {
	}

	public void setCommandListener(CommandListener listener) {
	}

	public int getWidth() {
		return x2me.port.Native.getScreenWidth();
	}

	public int getHeight() {
		return x2me.port.Native.getScreenHeight();
	}

	protected void sizeChanged(int w, int h) {
	}

	void showNotify() {
		sizeChanged(getWidth(), getHeight());
	}

	void hideNotify() {
	}
}
