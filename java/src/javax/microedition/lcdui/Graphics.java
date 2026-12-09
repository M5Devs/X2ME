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
 * software rasterizer that targets either the SDL2 framebuffer (via
 * x2me.port.Native) or a mutable Image pixel buffer.
 *
 * Phase 1 scope: solid fills, lines, rectangles, images and raw RGB blits.
 * Text, arcs, rounded rectangles and alpha gradients are tracked in
 * EXTRACTION_PLAN.md.
 */

package javax.microedition.lcdui;

import x2me.port.Native;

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

	private final Image target;

	private int color;
	private int translateX;
	private int translateY;
	private int clipX;
	private int clipY;
	private int clipWidth;
	private int clipHeight;
	private int strokeStyle = SOLID;
	private Font font = Font.getDefaultFont();

	Graphics() {
		this(null);
	}

	Graphics(Image image) {
		target = image;
		if (image != null) {
			clipWidth = image.getWidth();
			clipHeight = image.getHeight();
		} else {
			clipWidth = Native.getScreenWidth();
			clipHeight = Native.getScreenHeight();
		}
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
		while (true) {
			plot(x, y, argb);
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
		int x0 = x + translateX;
		int y0 = y + translateY;
		int x1 = x0 + width;
		int y1 = y0 + height;

		int cx0 = Math.max(x0, clipX);
		int cy0 = Math.max(y0, clipY);
		int cx1 = Math.min(x1, clipX + clipWidth);
		int cy1 = Math.min(y1, clipY + clipHeight);
		if (cx1 <= cx0 || cy1 <= cy0) {
			return;
		}

		int argb = 0xFF000000 | color;
		if (target == null) {
			Native.fillRect(cx0, cy0, cx1 - cx0, cy1 - cy0, argb);
		} else {
			int[] pixels = target.getPixelsInternal();
			int stride = target.getWidth();
			for (int py = cy0; py < cy1; py++) {
				int row = py * stride;
				for (int px = cx0; px < cx1; px++) {
					pixels[row + px] = argb;
				}
			}
		}
	}

	public void drawImage(Image image, int x, int y, int anchor) {
		if (image == null) {
			throw new NullPointerException();
		}
		int w = image.getWidth();
		int h = image.getHeight();
		int dx = x + translateX;
		int dy = y + translateY;

		if ((anchor & RIGHT) != 0) {
			dx -= w;
		} else if ((anchor & HCENTER) != 0) {
			dx -= w / 2;
		}
		if ((anchor & BOTTOM) != 0) {
			dy -= h;
		} else if ((anchor & VCENTER) != 0) {
			dy -= h / 2;
		}

		if (target == null) {
			Native.drawRGB(image.getPixelsInternal(), 0, w, dx, dy, w, h, true);
		} else {
			drawRGB(image.getPixelsInternal(), 0, w, dx, dy, w, h, true);
		}
	}

	public void drawRGB(int[] rgbData, int offset, int scanlength,
	                    int x, int y, int width, int height, boolean processAlpha) {
		int dx = x + translateX;
		int dy = y + translateY;

		if (target == null) {
			Native.drawRGB(rgbData, offset, scanlength, dx, dy, width, height, processAlpha);
			return;
		}

		int[] pixels = target.getPixelsInternal();
		int stride = target.getWidth();
		for (int row = 0; row < height; row++) {
			int py = dy + row;
			if (py < clipY || py >= clipY + clipHeight || py < 0 || py >= target.getHeight()) {
				continue;
			}
			int src = offset + row * scanlength;
			for (int col = 0; col < width; col++) {
				int px = dx + col;
				if (px < clipX || px >= clipX + clipWidth || px < 0 || px >= stride) {
					continue;
				}
				int srcColor = rgbData[src + col];
				if (processAlpha) {
					int alpha = (srcColor >>> 24) & 0xFF;
					if (alpha == 0) {
						continue;
					}
					if (alpha != 0xFF) {
						srcColor = blend(pixels[py * stride + px], srcColor, alpha);
					}
				} else {
					srcColor |= 0xFF000000;
				}
				pixels[py * stride + px] = srcColor;
			}
		}
	}

	public void getPixels(int[] pixels, int offset, int stride,
	                      int x, int y, int width, int height) {
		if (target == null) {
			throw new IllegalStateException("getPixels is only available on Image graphics");
		}
		int[] src = target.getPixelsInternal();
		int srcStride = target.getWidth();
		int srcX = x + translateX;
		int srcY = y + translateY;
		for (int row = 0; row < height; row++) {
			System.arraycopy(src, (srcY + row) * srcStride + srcX,
					pixels, offset + row * stride, width);
		}
	}

	public void drawString(String text, int x, int y, int anchor) {
		// TODO(phase 2): glyph rasterizer backed by the port layer.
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

	private void plot(int x, int y, int argb) {
		if (x < clipX || y < clipY || x >= clipX + clipWidth || y >= clipY + clipHeight) {
			return;
		}
		if (target == null) {
			if (x < 0 || y < 0 || x >= Native.getScreenWidth() || y >= Native.getScreenHeight()) {
				return;
			}
			Native.fillRect(x, y, 1, 1, argb);
		} else {
			if (x < 0 || y < 0 || x >= target.getWidth() || y >= target.getHeight()) {
				return;
			}
			target.getPixelsInternal()[y * target.getWidth() + x] = argb;
		}
	}

	private static int blend(int dst, int src, int alpha) {
		int inv = 255 - alpha;
		int r = (((src >> 16) & 0xFF) * alpha + ((dst >> 16) & 0xFF) * inv) / 255;
		int g = (((src >> 8) & 0xFF) * alpha + ((dst >> 8) & 0xFF) * inv) / 255;
		int b = ((src & 0xFF) * alpha + (dst & 0xFF) * inv) / 255;
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
