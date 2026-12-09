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
 * MODIFIED FOR X2ME: replaced the Android event queue and View plumbing with
 * synchronous painting into the shared ARGB screen surface.
 */

package javax.microedition.lcdui;

import javax.microedition.midlet.MIDlet;

import x2me.port.Screen;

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

	private final Graphics screenGraphics;
	private Displayable current;
	private boolean quitRequested;

	public static Display getDisplay(MIDlet midlet) {
		if (instance == null) {
			instance = new Display();
		}
		return instance;
	}

	private Display() {
		screenGraphics = new Graphics(Screen.getPixels(), Screen.getWidth(), Screen.getHeight());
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
		x2me.port.Native.vibrate(duration);
		return true;
	}

	public int numAlphaLevels() {
		return 256;
	}

	public int numColors() {
		return Integer.MAX_VALUE;
	}

	public int getBestImageHeight(int imageType) {
		return Screen.getHeight();
	}

	public int getBestImageWidth(int imageType) {
		return Screen.getWidth();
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
	 * Paints the current displayable into the shared screen surface and
	 * presents it. Called by the frame loop and by Canvas.repaint().
	 */
	public void repaint() {
		if (!(current instanceof Canvas)) {
			return;
		}
		screenGraphics.reset();
		((Canvas) current).paint(screenGraphics);
		Screen.present();
	}

	/** Blits an offscreen buffer region to the display (GameCanvas.flushGraphics). */
	public void flush(Image image, int x, int y, int width, int height) {
		if (image == null) {
			return;
		}
		screenGraphics.reset();
		screenGraphics.drawRegion(image, x, y, width, height, Graphics.TRANS_NONE,
				0, 0, Graphics.TOP | Graphics.LEFT);
	}

	public void dispatchKeyEvent(int type, int keyCode) {
		if (!(current instanceof Canvas)) {
			return;
		}
		Canvas canvas = (Canvas) current;
		switch (type) {
			case x2me.port.Native.KEY_EVENT_DOWN:
				canvas.postKeyPressed(keyCode);
				break;
			case x2me.port.Native.KEY_EVENT_UP:
				canvas.postKeyReleased(keyCode);
				break;
			case x2me.port.Native.KEY_EVENT_REPEAT:
				canvas.postKeyRepeated(keyCode);
				break;
			default:
				break;
		}
	}

	public void requestQuit() {
		quitRequested = true;
	}

	public boolean isQuitRequested() {
		return quitRequested;
	}
}
