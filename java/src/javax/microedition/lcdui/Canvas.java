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
 * MODIFIED FOR X2ME: replaced the Android GLSurfaceView/SurfaceHolder render
 * host with the SDL2-backed Graphics surface. Input is delivered by
 * Display.dispatchKey instead of Android MotionEvent/KeyEvent.
 */

package javax.microedition.lcdui;

public abstract class Canvas extends Displayable {
	public static final int KEY_POUND = 35;
	public static final int KEY_STAR = 42;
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

	public static final int KEY_UP = -1;
	public static final int KEY_DOWN = -2;
	public static final int KEY_LEFT = -3;
	public static final int KEY_RIGHT = -4;
	public static final int KEY_FIRE = -5;
	public static final int KEY_SOFT_LEFT = -6;
	public static final int KEY_SOFT_RIGHT = -7;
	public static final int KEY_CLEAR = -8;
	public static final int KEY_SEND = -10;
	public static final int KEY_END = -11;

	public static final int UP = 1;
	public static final int LEFT = 2;
	public static final int RIGHT = 5;
	public static final int DOWN = 6;
	public static final int FIRE = 8;
	public static final int GAME_A = 9;
	public static final int GAME_B = 10;
	public static final int GAME_C = 11;
	public static final int GAME_D = 12;

	private boolean fullScreenMode;

	protected Canvas() {
	}

	public void setFullScreenMode(boolean flag) {
		fullScreenMode = flag;
	}

	public boolean isFullScreenMode() {
		return fullScreenMode;
	}

	public boolean hasPointerEvents() {
		return false;
	}

	public boolean hasPointerMotionEvents() {
		return false;
	}

	public boolean hasRepeatEvents() {
		return true;
	}

	public boolean isDoubleBuffered() {
		return true;
	}

	public int getKeyCode(int gameAction) {
		switch (gameAction) {
			case UP: return KEY_UP;
			case DOWN: return KEY_DOWN;
			case LEFT: return KEY_LEFT;
			case RIGHT: return KEY_RIGHT;
			case FIRE: return KEY_FIRE;
			case GAME_A: return KEY_NUM1;
			case GAME_B: return KEY_NUM3;
			case GAME_C: return KEY_NUM5;
			case GAME_D: return KEY_NUM7;
			default: return 0;
		}
	}

	public int getGameAction(int keyCode) {
		switch (keyCode) {
			case KEY_UP: return UP;
			case KEY_DOWN: return DOWN;
			case KEY_LEFT: return LEFT;
			case KEY_RIGHT: return RIGHT;
			case KEY_FIRE: return FIRE;
			case KEY_NUM1: return GAME_A;
			case KEY_NUM3: return GAME_B;
			case KEY_NUM5: return GAME_C;
			case KEY_NUM7: return GAME_D;
			default: return 0;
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
			default:
				if (keyCode >= KEY_NUM0 && keyCode <= KEY_NUM9) {
					return String.valueOf((char) keyCode);
				}
				return null;
		}
	}

	public void repaint() {
		paint(new Graphics());
	}

	public void serviceRepaints() {
		repaint();
	}

	void dispatchKey(int keyCode) {
		keyPressed(keyCode);
	}

	protected abstract void paint(Graphics g);

	protected void keyPressed(int keyCode) {
	}

	protected void keyReleased(int keyCode) {
	}

	protected void keyRepeated(int keyCode) {
	}

	protected void pointerPressed(int x, int y) {
	}

	protected void pointerReleased(int x, int y) {
	}

	protected void pointerDragged(int x, int y) {
	}

	protected void showNotify() {
	}

	protected void hideNotify() {
	}
}
