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
 * MODIFIED FOR X2ME: android.graphics.Bitmap replaced by a plain ARGB int[].
 * Decoding goes through stb_image (PNG/JPEG/GIF/BMP) in the native layer and
 * resources are read from the MIDlet suite jar (or the classpath).
 */

package javax.microedition.lcdui;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import x2me.suite.SuiteContext;

public class Image {
	private final int width;
	private final int height;
	private final int[] pixels;
	private final boolean mutable;

	private Image(int width, int height, int[] pixels, boolean mutable) {
		this.width = width;
		this.height = height;
		this.pixels = pixels;
		this.mutable = mutable;
	}

	public static Image createImage(int width, int height) {
		checkSize(width, height);
		return new Image(width, height, new int[width * height], true);
	}

	public static Image createImage(int width, int height, int argb) {
		checkSize(width, height);
		int[] pixels = new int[width * height];
		for (int i = 0; i < pixels.length; i++) {
			pixels[i] = argb;
		}
		return new Image(width, height, pixels, true);
	}

	public static Image createImage(Image source) {
		if (source == null) {
			throw new NullPointerException();
		}
		int[] copy = new int[source.pixels.length];
		System.arraycopy(source.pixels, 0, copy, 0, copy.length);
		return new Image(source.width, source.height, copy, true);
	}

	public static Image createImage(String name) {
		byte[] data = SuiteContext.readResource(name);
		if (data == null) {
			throw new IllegalArgumentException("resource not found: " + name);
		}
		return createImage(data, 0, data.length);
	}

	public static Image createImage(byte[] imageData, int imageOffset, int imageLength) {
		if (imageData == null) {
			throw new NullPointerException();
		}
		int[] decoded = x2me.port.Native.decodeImage(imageData, imageOffset, imageLength);
		if (decoded == null || decoded.length < 2) {
			throw new IllegalArgumentException("unsupported image data");
		}
		int width = decoded[0];
		int height = decoded[1];
		if (width <= 0 || height <= 0 || decoded.length != 2 + width * height) {
			throw new IllegalArgumentException("corrupt image data");
		}
		int[] pixels = new int[width * height];
		for (int i = 0; i < pixels.length; i++) {
			pixels[i] = decoded[2 + i];
		}
		return new Image(width, height, pixels, false);
	}

	public static Image createImage(InputStream stream) throws IOException {
		if (stream == null) {
			throw new NullPointerException();
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buffer = new byte[4096];
		int read;
		while ((read = stream.read(buffer)) != -1) {
			out.write(buffer, 0, read);
		}
		byte[] data = out.toByteArray();
		return createImage(data, 0, data.length);
	}

	public static Image createRGBImage(int[] rgb, int width, int height, boolean processAlpha) {
		checkSize(width, height);
		if (rgb == null) {
			throw new NullPointerException();
		}
		int[] pixels = new int[width * height];
		System.arraycopy(rgb, 0, pixels, 0, pixels.length);
		if (!processAlpha) {
			for (int i = 0; i < pixels.length; i++) {
				pixels[i] |= 0xFF000000;
			}
		}
		return new Image(width, height, pixels, false);
	}

	public static Image createImage(Image source, int x, int y, int width, int height, int transform) {
		if (source == null) {
			throw new NullPointerException();
		}
		Image result = createImage(width, height);
		Graphics graphics = result.getGraphics();
		graphics.drawRegion(source, x, y, width, height, transform, 0, 0, Graphics.TOP | Graphics.LEFT);
		return result;
	}

	public Graphics getGraphics() {
		if (!mutable) {
			throw new IllegalStateException("image is immutable");
		}
		return new Graphics(this);
	}

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public boolean isMutable() {
		return mutable;
	}

	public void getRGB(int[] rgbData, int offset, int scanlength,
	                   int x, int y, int width, int height) {
		if (rgbData == null) {
			throw new NullPointerException();
		}
		for (int row = 0; row < height; row++) {
			int srcY = y + row;
			for (int col = 0; col < width; col++) {
				int srcX = x + col;
				int value = 0;
				if (srcX >= 0 && srcY >= 0 && srcX < this.width && srcY < this.height) {
					value = pixels[srcY * this.width + srcX];
				}
				rgbData[offset + row * scanlength + col] = value;
			}
		}
	}

	int[] getPixelsInternal() {
		return pixels;
	}

	private static void checkSize(int width, int height) {
		if (width <= 0 || height <= 0) {
			throw new IllegalArgumentException("invalid image size " + width + "x" + height);
		}
	}
}
