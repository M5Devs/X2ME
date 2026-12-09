/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2015-2016 Nickolay Savchenko
 * Copyright 2017-2018 Nikita Shakarun
 * Copyright 2022-2023 Arman Jussupgaliyev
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
 * MODIFIED FOR X2ME: replaced the Android event queue and View plumbing with a
 * synchronous single-threaded dispatch suitable for the SDL2 host.
 */

package javax.microedition.lcdui;

import javax.microedition.midlet.MIDlet;

public class Display {
	public static final int LIST_ELEMENT = 1;
	public static final int CHOICE_GROUP_ELEMENT = 2;
	public static final int ALERT = 3;

	public static final int COLOR_BACKGROUND = 0;
	public static final int COLOR_FOREGROUND = 1;
	public static final int COLOR_HIGHLIGHTED_BACKGROUND = 2;
	public static final int COLOR_HIGHLIGHTED_FOREGROUND = 3;
	public static final int COLOR_BORDER = 4;
	public static final int COLOR_HIGHLIGHTED_BORDER = 5;

	private static final int[] COLORS = {
			0xFFD0D0D0, 0xFF000080, 0xFF000080,
			0xFFFFFFFF, 0xFFFFFFFF, 0xFF000080
	};

	private static Display instance;

	private Displayable current;
	private boolean quitRequested;

	public static Display getDisplay(MIDlet midlet) {
		if (instance == null) {
			instance = new Display();
		}
		return instance;
	}

	private Display() {
	}

	public void setCurrent(Displayable disp) {
		if (disp == current) {
			return;
		}
		if (current != null) {
			current.hideNotify();
		}
		current = disp;
		if (disp != null) {
			disp.showNotify();
			repaint();
		}
	}

	public Displayable getCurrent() {
		return current;
	}

	public void callSerially(Runnable r) {
		if (r != null) {
			r.run();
		}
	}

	public boolean flashBacklight(int duration) {
		return false;
	}

	public boolean vibrate(int duration) {
		return false;
	}

	public int numAlphaLevels() {
		return 256;
	}

	public int numColors() {
		return Integer.MAX_VALUE;
	}

	public int getBestImageHeight(int imageType) {
		return 0;
	}

	public int getBestImageWidth(int imageType) {
		return 0;
	}

	public int getBorderStyle(boolean highlighted) {
		return highlighted ? Graphics.SOLID : Graphics.DOTTED;
	}

	public int getColor(int colorSpecifier) {
		return COLORS[colorSpecifier];
	}

	public boolean isColor() {
		return true;
	}

	/**
	 * Repaints the current displayable. X2ME drives frames from the host loop
	 * (see x2me.Launcher), so repaint is synchronous instead of queued.
	 */
	public void repaint() {
		if (current instanceof Canvas) {
			((Canvas) current).repaint();
		}
	}

	public void dispatchKey(int keyCode) {
		if (current instanceof Canvas) {
			((Canvas) current).dispatchKey(keyCode);
		}
	}

	public void requestQuit() {
		quitRequested = true;
	}

	public boolean isQuitRequested() {
		return quitRequested;
	}
}
