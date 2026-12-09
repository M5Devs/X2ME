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
 * MODIFIED FOR X2ME: the Android Bitmap/Canvas/Paint backend is replaced by a
 * portable software rasterizer over an ARGB int[] surface. No Android types
 * and no per-primitive JNI calls: the finished frame is uploaded once per
 * frame through x2me.port.Screen.
 */

package javax.microedition.lcdui;

public class Graphics {
	public static final int HCENTER = 1;
	public static final int VCENTER = 2;
	public static final int LEFT = 4;
	public static final int RIGHT = 8;
	public static final int TOP = 16;
	public static final int BOTTOM = 32;
	public static final int BASELINE = 64;

	public static final int SOLID = 0;
	public static final int DOTTED = 1;

	public static final int TRANS_NONE = 0;
	public static final int TRANS_MIRROR_ROT180 = 1;
	public static final int TRANS_MIRROR = 2;
	public static final int TRANS_ROT180 = 3;
	public static final int TRANS_MIRROR_ROT270 = 4;
	public static final int TRANS_ROT90 = 5;
	public static final int TRANS_ROT270 = 6;
	public static final int TRANS_MIRROR_ROT90 = 7;

	private final int[] buffer;
	private final int width;
	private final int height;

	private int color;
	private int translateX;
	private int translateY;
	private int clipX;
	private int clipY;
	private int clipWidth;
	private int clipHeight;
	private int strokeStyle = SOLID;
	private Font font = Font.getDefaultFont();

	Graphics(int[] buffer, int width, int height) {
		this.buffer = buffer;
		this.width = width;
		this.height = height;
		clipWidth = width;
		clipHeight = height;
	}

	Graphics(Image image) {
		this(image.getPixelsInternal(), image.getWidth(), image.getHeight());
	}

	/** Resets the transient state before a new frame is painted. */
	void reset() {
		color = 0;
		translateX = 0;
		translateY = 0;
		clipX = 0;
		clipY = 0;
		clipWidth = width;
		clipHeight = height;
		strokeStyle = SOLID;
		font = Font.getDefaultFont();
	}

	public void setColor(int rgb) {
		color = rgb & 0x00FFFFFF;
	}

	public void setColor(int red, int green, int blue) {
		color = ((red & 0xFF) << 16) | ((green & 0xFF) << 8) | (blue & 0xFF);
	}

	public int getColor() {
		return color;
	}

	public void setGrayScale(int value) {
		value &= 0xFF;
		setColor(value, value, value);
	}

	public int getGrayScale() {
		return ((color >> 16) & 0xFF) * 30 / 100
				+ ((color >> 8) & 0xFF) * 59 / 100
				+ (color & 0xFF) * 11 / 100;
	}

	public int getRedComponent() {
		return (color >> 16) & 0xFF;
	}

	public int getGreenComponent() {
		return (color >> 8) & 0xFF;
	}

	public int getBlueComponent() {
		return color & 0xFF;
	}

	public int getDisplayColor(int color) {
		return color;
	}

	public void setStrokeStyle(int stroke) {
		if (stroke != SOLID && stroke != DOTTED) {
			throw new IllegalArgumentException("bad stroke style: " + stroke);
		}
		strokeStyle = stroke;
	}

	public int getStrokeStyle() {
		return strokeStyle;
	}

	public void setFont(Font font) {
		if (font == null) {
			throw new NullPointerException();
		}
		this.font = font;
	}

	public Font getFont() {
		return font;
	}

	public void setClip(int x, int y, int width, int height) {
		clipX = x;
		clipY = y;
		clipWidth = width;
		clipHeight = height;
	}

	public void clipRect(int x, int y, int width, int height) {
		int x2 = Math.min(clipX + clipWidth, x + width);
		int y2 = Math.min(clipY + clipHeight, y + height);
		clipX = Math.max(clipX, x);
		clipY = Math.max(clipY, y);
		clipWidth = Math.max(0, x2 - clipX);
		clipHeight = Math.max(0, y2 - clipY);
	}

	public int getClipX() {
		return clipX;
	}

	public int getClipY() {
		return clipY;
	}

	public int getClipWidth() {
		return clipWidth;
	}

	public int getClipHeight() {
		return clipHeight;
	}

	public void translate(int dx, int dy) {
		translateX += dx;
		translateY += dy;
	}

	public int getSurfaceWidth() {
		return width;
	}

	public int getSurfaceHeight() {
		return height;
	}

	public int getTranslateX() {
		return translateX;
	}

	public int getTranslateY() {
		return translateY;
	}

	public void drawLine(int x1, int y1, int x2, int y2) {
		int argb = 0xFF000000 | color;
		int dx = Math.abs(x2 - x1);
		int dy = Math.abs(y2 - y1);
		int sx = x1 < x2 ? 1 : -1;
		int sy = y1 < y2 ? 1 : -1;
		int err = dx - dy;
		int x = x1 + translateX;
		int y = y1 + translateY;
		int endX = x2 + translateX;
		int endY = y2 + translateY;
		boolean dotted = strokeStyle == DOTTED;
		while (true) {
			if (!dotted || ((x + y) & 1) == 0) {
				plot(x, y, argb);
			}
			if (x == endX && y == endY) {
				break;
			}
			int e2 = err * 2;
			if (e2 > -dy) {
				err -= dy;
				x += sx;
			}
			if (e2 < dx) {
				err += dx;
				y += sy;
			}
		}
	}

	public void drawRect(int x, int y, int width, int height) {
		if (width <= 0 || height <= 0) {
			return;
		}
		drawLine(x, y, x + width - 1, y);
		drawLine(x, y, x, y + height - 1);
		drawLine(x + width - 1, y, x + width - 1, y + height - 1);
		drawLine(x, y + height - 1, x + width - 1, y + height - 1);
	}

	public void fillRect(int x, int y, int width, int height) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int argb = 0xFF000000 | color;
		int x0 = Math.max(x + translateX, clipX);
		int y0 = Math.max(y + translateY, clipY);
		int x1 = Math.min(x + translateX + width, clipX + clipWidth);
		int y1 = Math.min(y + translateY + height, clipY + clipHeight);
		x0 = Math.max(x0, 0);
		y0 = Math.max(y0, 0);
		x1 = Math.min(x1, width());
		y1 = Math.min(y1, height());
		for (int py = y0; py < y1; py++) {
			int row = py * this.width;
			for (int px = x0; px < x1; px++) {
				buffer[row + px] = argb;
			}
		}
	}

	public void drawRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int aw = Math.min(Math.abs(arcWidth), width);
		int ah = Math.min(Math.abs(arcHeight), height);
		if (aw == 0 || ah == 0) {
			drawRect(x, y, width, height);
			return;
		}
		int rx = aw / 2;
		int ry = ah / 2;
		drawLine(x + rx, y, x + width - rx - 1, y);
		drawLine(x + rx, y + height - 1, x + width - rx - 1, y + height - 1);
		drawLine(x, y + ry, x, y + height - ry - 1);
		drawLine(x + width - 1, y + ry, x + width - 1, y + height - ry - 1);
		drawArc(x, y, 2 * rx, 2 * ry, 90, 90);
		drawArc(x + width - 2 * rx, y, 2 * rx, 2 * ry, 0, 90);
		drawArc(x + width - 2 * rx, y + height - 2 * ry, 2 * rx, 2 * ry, 270, 90);
		drawArc(x, y + height - 2 * ry, 2 * rx, 2 * ry, 180, 90);
	}

	public void fillRoundRect(int x, int y, int width, int height, int arcWidth, int arcHeight) {
		if (width <= 0 || height <= 0) {
			return;
		}
		int aw = Math.min(Math.abs(arcWidth), width);
		int ah = Math.min(Math.abs(arcHeight), height);
		if (aw == 0 || ah == 0) {
			fillRect(x, y, width, height);
			return;
		}
		int rx = aw / 2;
		int ry = ah / 2;
		int argb = 0xFF000000 | color;
		int cxLeft = x + rx;
		int cxRight = x + width - rx - 1;
		int cyTop = y + ry;
		int cyBottom = y + height - ry - 1;
		long rx2 = (long) rx * rx;
		long ry2 = (long) ry * ry;
		long limit = rx2 * ry2;
		for (int py = y; py < y + height; py++) {
			int ty = py + translateY;
			if (ty < clipY || ty >= clipY + clipHeight || ty < 0 || ty >= height()) {
				continue;
			}
			int row = ty * this.width;
			for (int px = x; px < x + width; px++) {
				int tx = px + translateX;
				if (tx < clipX || tx >= clipX + clipWidth || tx < 0 || tx >= width()) {
					continue;
				}
				boolean inside;
				if (px >= cxLeft && px <= cxRight) {
					inside = true;
				} else if (py >= cyTop && py <= cyBottom) {
					inside = true;
				} else {
					long dx = px < cxLeft ? cxLeft - px : px - cxRight;
					long dy = py < cyTop ? cyTop - py : py - cyBottom;
					inside = dx * dx * ry2 + dy * dy * rx2 <= limit;
				}
				if (inside) {
					buffer[row + tx] = argb;
				}
			}
		}
	}

	public void drawArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
		if (width <= 0 || height <= 0 || arcAngle == 0) {
			return;
		}
		int steps = Math.max(4, Math.abs(arcAngle) / 3);
		double cx = x + translateX + width / 2.0;
		double cy = y + translateY + height / 2.0;
		double rx = width / 2.0;
		double ry = height / 2.0;
		int prevX = 0;
		int prevY = 0;
		for (int i = 0; i <= steps; i++) {
			double angle = Math.toRadians(startAngle + (double) arcAngle * i / steps);
			int px = (int) Math.round(cx + rx * Math.cos(angle));
			int py = (int) Math.round(cy - ry * Math.sin(angle));
			if (i > 0) {
				drawLineRaw(prevX, prevY, px, py, 0xFF000000 | color);
			}
			prevX = px;
			prevY = py;
		}
	}

	public void fillArc(int x, int y, int width, int height, int startAngle, int arcAngle) {
		if (width <= 0 || height <= 0 || arcAngle == 0) {
			return;
		}
		int steps = Math.max(8, Math.abs(arcAngle));
		double cx = x + translateX + width / 2.0;
		double cy = y + translateY + height / 2.0;
		double rx = width / 2.0;
		double ry = height / 2.0;
		int argb = 0xFF000000 | color;
		int centerX = (int) Math.round(cx);
		int centerY = (int) Math.round(cy);
		for (int i = 0; i <= steps; i++) {
			double angle = Math.toRadians(startAngle + (double) arcAngle * i / steps);
			int px = (int) Math.round(cx + rx * Math.cos(angle));
			int py = (int) Math.round(cy - ry * Math.sin(angle));
			drawLineRaw(centerX, centerY, px, py, argb);
		}
	}

	public void fillTriangle(int x1, int y1, int x2, int y2, int x3, int y3) {
		int argb = 0xFF000000 | color;
		int minY = Math.min(y1, Math.min(y2, y3));
		int maxY = Math.max(y1, Math.max(y2, y3));
		for (int y = minY; y <= maxY; y++) {
			int xa = Integer.MAX_VALUE;
			int xb = Integer.MIN_VALUE;
			int[] xs = new int[3];
			int[] ys = new int[3];
			xs[0] = x1; ys[0] = y1;
			xs[1] = x2; ys[1] = y2;
			xs[2] = x3; ys[2] = y3;
			for (int i = 0; i < 3; i++) {
				int j = (i + 1) % 3;
				if ((ys[i] <= y && ys[j] >= y) || (ys[j] <= y && ys[i] >= y)) {
					if (ys[i] == ys[j]) {
						xa = Math.min(xa, Math.min(xs[i], xs[j]));
						xb = Math.max(xb, Math.max(xs[i], xs[j]));
					} else {
						int x = xs[i] + (xs[j] - xs[i]) * (y - ys[i]) / (ys[j] - ys[i]);
						xa = Math.min(xa, x);
						xb = Math.max(xb, x);
					}
				}
			}
			if (xa <= xb) {
				drawLineRaw(xa + translateX, y + translateY, xb + translateX, y + translateY, argb);
			}
		}
	}

	public void drawImage(Image image, int x, int y, int anchor) {
		if (image == null) {
			throw new NullPointerException();
		}
		drawRegion(image, 0, 0, image.getWidth(), image.getHeight(), TRANS_NONE, x, y, anchor);
	}

	public void drawRegion(Image src, int xSrc, int ySrc, int width, int height,
	                       int transform, int xDest, int yDest, int anchor) {
		if (src == null) {
			throw new NullPointerException();
		}
		if (width <= 0 || height <= 0) {
			return;
		}
		boolean swap = transform == TRANS_ROT90 || transform == TRANS_ROT270
				|| transform == TRANS_MIRROR_ROT90 || transform == TRANS_MIRROR_ROT270;
		int tw = swap ? height : width;
		int th = swap ? width : height;
		int dx = anchorX(xDest + translateX, tw, anchor);
		int dy = anchorY(yDest + translateY, th, anchor);

		int x0 = Math.max(dx, clipX);
		int y0 = Math.max(dy, clipY);
		int x1 = Math.min(dx + tw, clipX + clipWidth);
		int y1 = Math.min(dy + th, clipY + clipHeight);
		x0 = Math.max(x0, 0);
		y0 = Math.max(y0, 0);
		x1 = Math.min(x1, width());
		y1 = Math.min(y1, height());

		int[] srcPixels = src.getPixelsInternal();
		int srcWidth = src.getWidth();
		int srcHeight = src.getHeight();
		for (int py = y0; py < y1; py++) {
			int j = py - dy;
			int row = py * this.width;
			for (int px = x0; px < x1; px++) {
				int i = px - dx;
				int sx;
				int sy;
				switch (transform) {
					case TRANS_MIRROR_ROT180: sx = i; sy = height - 1 - j; break;
					case TRANS_MIRROR: sx = width - 1 - i; sy = j; break;
					case TRANS_ROT180: sx = width - 1 - i; sy = height - 1 - j; break;
					case TRANS_MIRROR_ROT270: sx = j; sy = i; break;
					case TRANS_ROT90: sx = j; sy = height - 1 - i; break;
					case TRANS_ROT270: sx = width - 1 - j; sy = i; break;
					case TRANS_MIRROR_ROT90: sx = width - 1 - j; sy = height - 1 - i; break;
					default: sx = i; sy = j; break;
				}
				int sxp = xSrc + sx;
				int syp = ySrc + sy;
				if (sxp < 0 || syp < 0 || sxp >= srcWidth || syp >= srcHeight) {
					continue;
				}
				int srcColor = srcPixels[syp * srcWidth + sxp];
				int alpha = (srcColor >>> 24) & 0xFF;
				if (alpha == 0) {
					continue;
				}
				int dstIndex = row + px;
				if (alpha == 0xFF) {
					buffer[dstIndex] = 0xFF000000 | srcColor;
				} else {
					buffer[dstIndex] = blend(buffer[dstIndex], srcColor, alpha);
				}
			}
		}
	}

	public void drawRGB(int[] rgbData, int offset, int scanlength,
	                    int x, int y, int width, int height, boolean processAlpha) {
		if (rgbData == null) {
			throw new NullPointerException();
		}
		int dx = x + translateX;
		int dy = y + translateY;
		for (int row = 0; row < height; row++) {
			int py = dy + row;
			if (py < clipY || py >= clipY + clipHeight || py < 0 || py >= height()) {
				continue;
			}
			int dstRow = py * this.width;
			int srcRow = offset + row * scanlength;
			for (int col = 0; col < width; col++) {
				int px = dx + col;
				if (px < clipX || px >= clipX + clipWidth || px < 0 || px >= width()) {
					continue;
				}
				int srcColor = rgbData[srcRow + col];
				if (processAlpha) {
					int alpha = (srcColor >>> 24) & 0xFF;
					if (alpha == 0) {
						continue;
					}
					if (alpha != 0xFF) {
						srcColor = blend(buffer[dstRow + px], srcColor, alpha);
					}
				} else {
					srcColor |= 0xFF000000;
				}
				buffer[dstRow + px] = srcColor;
			}
		}
	}

	public void getPixels(int[] pixels, int offset, int stride,
	                      int x, int y, int width, int height) {
		int x0 = x + translateX;
		int y0 = y + translateY;
		for (int row = 0; row < height; row++) {
			System.arraycopy(buffer, (y0 + row) * this.width + x0,
					pixels, offset + row * stride, width);
		}
	}

	public void drawString(String text, int x, int y, int anchor) {
		if (text == null) {
			throw new NullPointerException();
		}
		int scale = font.getScale();
		int advance = font.charWidth('M');
		int textWidth = advance * text.length();
		int textHeight = font.getHeight();
		int x0 = x + translateX;
		int y0 = y + translateY;
		if ((anchor & RIGHT) != 0) {
			x0 -= textWidth;
		} else if ((anchor & HCENTER) != 0) {
			x0 -= textWidth / 2;
		}
		if ((anchor & BOTTOM) != 0) {
			y0 -= textHeight;
		} else if ((anchor & VCENTER) != 0) {
			y0 -= textHeight / 2;
		} else if ((anchor & BASELINE) != 0) {
			y0 -= font.getBaselinePosition();
		}
		int argb = 0xFF000000 | color;
		int px = x0;
		for (int i = 0; i < text.length(); i++) {
			drawGlyph(text.charAt(i), px, y0, scale, argb);
			px += advance;
		}
		if (font.isUnderlined() && text.length() > 0) {
			fillRect(x0 - translateX, y0 - translateY + font.getBaselinePosition() + 1,
					textWidth, Math.max(1, scale));
		}
	}

	public void drawChar(char character, int x, int y, int anchor) {
		drawString(String.valueOf(character), x, y, anchor);
	}

	public void drawChars(char[] data, int offset, int length, int x, int y, int anchor) {
		drawString(new String(data, offset, length), x, y, anchor);
	}

	public void drawSubstring(String str, int offset, int len, int x, int y, int anchor) {
		drawString(str.substring(offset, offset + len), x, y, anchor);
	}

	private void drawGlyph(int ch, int x, int y, int scale, int argb) {
		boolean bold = font.isBold();
		boolean italic = font.isItalic();
		for (int row = 0; row < BitmapFont.GLYPH_HEIGHT; row++) {
			int bits = BitmapFont.row(ch, row);
			if (bits == 0) {
				continue;
			}
			int shift = italic ? (BitmapFont.GLYPH_HEIGHT - 1 - row) / 3 : 0;
			for (int col = 0; col < BitmapFont.GLYPH_WIDTH; col++) {
				if ((bits & (1 << col)) == 0) {
					continue;
				}
				int px = x + (col + shift) * scale;
				int py = y + row * scale;
				fillScaled(px, py, scale, argb);
				if (bold) {
					fillScaled(px + 1, py, scale, argb);
				}
			}
		}
	}

	private void fillScaled(int x, int y, int scale, int argb) {
		if (scale == 1) {
			plot(x, y, argb);
			return;
		}
		for (int dy = 0; dy < scale; dy++) {
			for (int dx = 0; dx < scale; dx++) {
				plot(x + dx, y + dy, argb);
			}
		}
	}

	private int anchorX(int x, int objectWidth, int anchor) {
		if ((anchor & RIGHT) != 0) {
			return x - objectWidth;
		}
		if ((anchor & HCENTER) != 0) {
			return x - objectWidth / 2;
		}
		return x;
	}

	private int anchorY(int y, int objectHeight, int anchor) {
		if ((anchor & BOTTOM) != 0) {
			return y - objectHeight;
		}
		if ((anchor & VCENTER) != 0) {
			return y - objectHeight / 2;
		}
		if ((anchor & BASELINE) != 0) {
			return y - font.getBaselinePosition();
		}
		return y;
	}

	private void drawLineRaw(int x1, int y1, int x2, int y2, int argb) {
		int dx = Math.abs(x2 - x1);
		int dy = Math.abs(y2 - y1);
		int sx = x1 < x2 ? 1 : -1;
		int sy = y1 < y2 ? 1 : -1;
		int err = dx - dy;
		while (true) {
			plot(x1, y1, argb);
			if (x1 == x2 && y1 == y2) {
				break;
			}
			int e2 = err * 2;
			if (e2 > -dy) {
				err -= dy;
				x1 += sx;
			}
			if (e2 < dx) {
				err += dx;
				y1 += sy;
			}
		}
	}

	private void plot(int x, int y, int argb) {
		if (x < clipX || y < clipY || x >= clipX + clipWidth || y >= clipY + clipHeight) {
			return;
		}
		if (x < 0 || y < 0 || x >= this.width || y >= this.height) {
			return;
		}
		buffer[y * this.width + x] = argb;
	}

	private int width() {
		return this.width;
	}

	private int height() {
		return this.height;
	}

	private static int blend(int dst, int src, int alpha) {
		int inv = 255 - alpha;
		int r = (((src >> 16) & 0xFF) * alpha + ((dst >> 16) & 0xFF) * inv) / 255;
		int g = (((src >> 8) & 0xFF) * alpha + ((dst >> 8) & 0xFF) * inv) / 255;
		int b = ((src & 0xFF) * alpha + (dst & 0xFF) * inv) / 255;
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
