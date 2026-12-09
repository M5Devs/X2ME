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
 * MODIFIED FOR X2ME: Android Paint/Typeface metrics replaced by the embedded
 * public-domain 8x8 bitmap font (BitmapFont). Sizes scale that font, styles
 * are synthesized, so text rendering is identical on every platform.
 */

package javax.microedition.lcdui;

import java.util.Hashtable;

public class Font {
	public static final int FACE_SYSTEM = 0;
	public static final int FACE_MONOSPACE = 32;
	public static final int FACE_PROPORTIONAL = 64;

	public static final int STYLE_PLAIN = 0;
	public static final int STYLE_BOLD = 1;
	public static final int STYLE_ITALIC = 2;
	public static final int STYLE_UNDERLINED = 4;

	public static final int SIZE_SMALL = 8;
	public static final int SIZE_MEDIUM = 0;
	public static final int SIZE_LARGE = 16;

	private static final Hashtable CACHE = new Hashtable();
	private static final Font DEFAULT = new Font(FACE_SYSTEM, STYLE_PLAIN, SIZE_MEDIUM);

	private final int face;
	private final int style;
	private final int size;
	private final int scale;

	private Font(int face, int style, int size) {
		this.face = face;
		this.style = style;
		this.size = size;
		this.scale = size == SIZE_LARGE ? 2 : 1;
	}

	public static Font getFont(int face, int style, int size) {
		int key = (face & 0xFF) << 16 | (style & 0xFF) << 8 | (size & 0xFF);
		Integer boxed = new Integer(key);
		Font font = (Font) CACHE.get(boxed);
		if (font == null) {
			font = new Font(face, style, size);
			CACHE.put(boxed, font);
		}
		return font;
	}

	public static Font getDefaultFont() {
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

	public boolean isPlain() {
		return (style & (STYLE_BOLD | STYLE_ITALIC)) == 0;
	}

	public boolean isBold() {
		return (style & STYLE_BOLD) != 0;
	}

	public boolean isItalic() {
		return (style & STYLE_ITALIC) != 0;
	}

	public boolean isUnderlined() {
		return (style & STYLE_UNDERLINED) != 0;
	}

	public int getHeight() {
		return BitmapFont.GLYPH_HEIGHT * scale + 2;
	}

	public int getBaselinePosition() {
		return BitmapFont.GLYPH_HEIGHT * scale;
	}

	public int charWidth(char ch) {
		return BitmapFont.GLYPH_WIDTH * scale;
	}

	public int charsWidth(char[] ch, int offset, int length) {
		return length * charWidth('M');
	}

	public int stringWidth(String str) {
		if (str == null) {
			throw new NullPointerException();
		}
		return str.length() * charWidth('M');
	}

	public int substringWidth(String str, int offset, int length) {
		return length * charWidth('M');
	}

	int getScale() {
		return scale;
	}
}
