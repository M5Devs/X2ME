/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2015-2020 Nickolay Savchenko
 * Copyright 2017-2023 Nikita Shakarun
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
 * MODIFIED FOR X2ME: key events are delivered synchronously from the SDL2
 * host loop (postKeyPressed/postKeyReleased/postKeyRepeated) instead of an
 * Android Handler, and repaint() draws straight into the shared screen
 * surface.
 */

package javax.microedition.lcdui;

public abstract class Canvas extends Displayable {
	public static final int KEY_UP = -1;
	public static final int KEY_DOWN = -2;
	public static final int KEY_LEFT = -3;
	public static final int KEY_RIGHT = -4;
	public static final int KEY_FIRE = -5;
	public static final int KEY_SOFT_LEFT = -6;
	public static final int KEY_SOFT_RIGHT = -7;
	public static final int KEY_CLEAR = -8;

	public static final int KEY_NUM0 = 48;
	public static final int KEY_NUM1 = 49;
	public static final int KEY_NUM2 = 50;
	public static final int KEY_NUM3 = 51;
	public static final int KEY_NUM4 = 52;
	public static final int KEY_NUM5 = 53;
	public static final int KEY_NUM6 = 54;
	public static final int KEY_NUM7 = 55;
	public static final int KEY_NUM8 = 56;
	public static final int KEY_NUM9 = 57;
	public static final int KEY_STAR = 42;
	public static final int KEY_POUND = 35;

	public static final int UP = 1;
	public static final int DOWN = 2;
	public static final int LEFT = 3;
	public static final int RIGHT = 4;
	public static final int FIRE = 5;
	public static final int GAME_A = 6;
	public static final int GAME_B = 7;
	public static final int GAME_C = 8;
	public static final int GAME_D = 9;

	protected int width;
	protected int height;
	protected int maxHeight;

	protected Canvas() {
		this(false);
	}

	protected Canvas(boolean fullScreen) {
		this.fullScreen = fullScreen;
		width = x2me.port.Native.getScreenWidth();
		height = x2me.port.Native.getScreenHeight();
		maxHeight = height;
	}

	protected abstract void paint(Graphics g);

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public boolean isDoubleBuffered() {
		return true;
	}

	/**
	 * Requests a repaint. Deliberately non-blocking: many MIDlets call
	 * repaint() from inside paint() to drive an animation loop, so the actual
	 * paint runs once per frame from the host loop.
	 */
	public void repaint() {
		Display.getDisplay(null).repaint();
	}

	public void repaint(int x, int y, int width, int height) {
		Display.getDisplay(null).repaint();
	}

	/**
	 * Blocks until the pending repaint has been painted. Called from inside
	 * paint() the request is deferred to the next frame instead of recursing
	 * into paint() on the same stack.
	 */
	public void serviceRepaints() {
		Display.getDisplay(null).serviceRepaints();
	}

	public void setFullScreenMode(boolean mode) {
		fullScreen = mode;
	}

	public boolean isFullScreen() {
		return fullScreen;
	}

	public boolean hasPointerEvents() {
		return true;
	}

	public boolean hasPointerMotionEvents() {
		return true;
	}

	public boolean hasRepeatEvents() {
		return true;
	}


	public int getGameAction(int keyCode) {
		switch (keyCode) {
			case KEY_UP:
			case KEY_NUM2:
				return UP;
			case KEY_DOWN:
			case KEY_NUM8:
				return DOWN;
			case KEY_LEFT:
			case KEY_NUM4:
				return LEFT;
			case KEY_RIGHT:
			case KEY_NUM6:
				return RIGHT;
			case KEY_FIRE:
			case KEY_NUM5:
				return FIRE;
			case KEY_NUM7:
				return GAME_A;
			case KEY_NUM9:
				return GAME_B;
			case KEY_STAR:
				return GAME_C;
			case KEY_POUND:
				return GAME_D;
			default:
				return 0;
		}
	}

	public String getKeyName(int keyCode) {
		switch (keyCode) {
			case KEY_UP: return "UP";
			case KEY_DOWN: return "DOWN";
			case KEY_LEFT: return "LEFT";
			case KEY_RIGHT: return "RIGHT";
			case KEY_FIRE: return "FIRE";
			case KEY_SOFT_LEFT: return "SOFT_LEFT";
			case KEY_SOFT_RIGHT: return "SOFT_RIGHT";
			case KEY_CLEAR: return "CLEAR";
			case KEY_STAR: return "STAR";
			case KEY_POUND: return "POUND";
			default:
				if (keyCode >= 32 && keyCode < 127) {
					return String.valueOf((char) keyCode);
				}
				return "UNKNOWN";
		}
	}

	public int getKeyCode(int gameAction) {
		switch (gameAction) {
			case UP:
				return KEY_UP;
			case DOWN:
				return KEY_DOWN;
			case LEFT:
				return KEY_LEFT;
			case RIGHT:
				return KEY_RIGHT;
			case FIRE:
				return KEY_FIRE;
			case GAME_A:
				return KEY_NUM7;
			case GAME_B:
				return KEY_NUM9;
			case GAME_C:
				return KEY_STAR;
			case GAME_D:
				return KEY_POUND;
			default:
				return 0;
		}
	}

	protected void keyPressed(int keyCode) {
	}

	protected void keyReleased(int keyCode) {
	}

	protected void keyRepeated(int keyCode) {
	}

	/** Called by the system when this canvas becomes the current screen. */
	protected void showNotify() {
	}

	/** Called by the system when this canvas is no longer current. */
	protected void hideNotify() {
	}

	void onShow() {
		super.onShow();
		showNotify();
	}

	void onHide() {
		hideNotify();
		super.onHide();
	}

	/** Called by the display for every host key-down event. */
	protected void postKeyPressed(int keyCode) {
		keyPressed(keyCode);
	}

	/** Called by the display for every host key-up event. */
	protected void postKeyReleased(int keyCode) {
		keyReleased(keyCode);
	}

	/** Called by the display for every host key-repeat event. */
	protected void postKeyRepeated(int keyCode) {
		keyRepeated(keyCode);
	}

	protected void pointerPressed(int x, int y) {
	}

	protected void pointerReleased(int x, int y) {
	}

	protected void pointerDragged(int x, int y) {
	}

	protected void postPointerPressed(int x, int y) {
		pointerPressed(x, y);
	}

	protected void postPointerReleased(int x, int y) {
		pointerReleased(x, y);
	}

	protected void postPointerDragged(int x, int y) {
		pointerDragged(x, y);
	}

	/**
	 * Copies a region of an offscreen image to the display. X2ME already
	 * presents once per frame, so this is a plain blit plus present.
	 */
	protected void flushBuffer(Image image, int x, int y, int width, int height) {
		Display.getDisplay(null).flush(image, x, y, width, height);
	}
}
