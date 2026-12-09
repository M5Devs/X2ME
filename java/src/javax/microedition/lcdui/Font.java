/*
 * Copyright 2012 Kulikov Dmitriy
 * Copyright 2015-2020 Nikita Shakarun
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
 * MODIFIED FOR X2ME: Android Paint text metrics replaced by fixed-size
 * placeholder metrics until the native font backend lands (phase 2).
 */

package javax.microedition.lcdui;

public class Font {
	public static final int FACE_MONOSPACE = 32;
	public static final int FACE_PROPORTIONAL = 64;
	public static final int FACE_SYSTEM = 0;

	public static final int SIZE_LARGE = 16;
	public static final int SIZE_MEDIUM = 0;
	public static final int SIZE_SMALL = 8;

	public static final int STYLE_BOLD = 1;
	public static final int STYLE_ITALIC = 2;
	public static final int STYLE_PLAIN = 0;
	public static final int STYLE_UNDERLINED = 4;

	public static final int FONT_STATIC_TEXT = 0;
	public static final int FONT_INPUT_TEXT = 1;

	private static final Font DEFAULT = new Font(FACE_SYSTEM, STYLE_PLAIN, SIZE_MEDIUM);

	private final int face;
	private final int style;
	private final int size;

	private Font(int face, int style, int size) {
		this.face = face;
		this.style = style;
		this.size = size;
	}

	public static Font getDefaultFont() {
		return DEFAULT;
	}

	public static Font getFont(int fontSpecifier) {
		return DEFAULT;
	}

	public static Font getFont(int face, int style, int size) {
		return DEFAULT;
	}

	public int getFace() {
		return face;
	}

	public int getStyle() {
		return style;
	}

	public int getSize() {
		return size;
	}

	public int getHeight() {
		switch (size) {
			case SIZE_SMALL: return 9;
			case SIZE_LARGE: return 18;
			default: return 13;
		}
	}

	public int getBaselinePosition() {
		return getHeight() - 3;
	}

	public int charWidth(char c) {
		return 6;
	}

	public int charsWidth(char[] ch, int offset, int length) {
		return 6 * length;
	}

	public int stringWidth(String text) {
		return text == null ? 0 : 6 * text.length();
	}

	public int substringWidth(String str, int offset, int len) {
		return 6 * len;
	}

	public boolean isBold() {
		return (style & STYLE_BOLD) != 0;
	}

	public boolean isPlain() {
		return style == STYLE_PLAIN;
	}

	public boolean isItalic() {
		return (style & STYLE_ITALIC) != 0;
	}

	public boolean isUnderlined() {
		return (style & STYLE_UNDERLINED) != 0;
	}
}
