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
 * MODIFIED FOR X2ME: mutable image backed by an ARGB int[] instead of
 * android.graphics.Bitmap; decoding of PNG/JPEG assets is deferred to the
 * port layer (see EXTRACTION_PLAN.md).
 */

package javax.microedition.lcdui;

public class Image {
	private final int width;
	private final int height;
	private final boolean mutable;
	private final int[] pixels;

	private Image(int width, int height, boolean mutable, int[] pixels) {
		this.width = width;
		this.height = height;
		this.mutable = mutable;
		this.pixels = pixels;
	}

	public static Image createImage(int width, int height) {
		if (width <= 0 || height <= 0) {
			throw new IllegalArgumentException("bad image size: " + width + "x" + height);
		}
		return new Image(width, height, true, new int[width * height]);
	}

	public static Image createImage(int width, int height, int argb) {
		Image image = createImage(width, height);
		java.util.Arrays.fill(image.pixels, argb | 0xFF000000);
		return image;
	}

	public static Image createRGBImage(int[] rgb, int width, int height, boolean processAlpha) {
		if (rgb == null || width <= 0 || height <= 0 || rgb.length < width * height) {
			throw new IllegalArgumentException("bad RGB image");
		}
		int[] copy = new int[width * height];
		if (processAlpha) {
			System.arraycopy(rgb, 0, copy, 0, copy.length);
		} else {
			for (int i = 0; i < copy.length; i++) {
				copy[i] = rgb[i] | 0xFF000000;
			}
		}
		return new Image(width, height, false, copy);
	}

	public static Image createImage(Image source) {
		if (source == null) {
			throw new NullPointerException();
		}
		int[] copy = new int[source.pixels.length];
		System.arraycopy(source.pixels, 0, copy, 0, copy.length);
		return new Image(source.width, source.height, false, copy);
	}

	public Graphics getGraphics() {
		if (!mutable) {
			throw new IllegalStateException("image is immutable");
		}
		return new Graphics(this);
	}

	public boolean isMutable() {
		return mutable;
	}

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public void getRGB(int[] rgbData, int offset, int scanlength,
	                   int x, int y, int width, int height) {
		for (int row = 0; row < height; row++) {
			System.arraycopy(pixels, (y + row) * this.width + x,
					rgbData, offset + row * scanlength, width);
		}
	}

	int[] getPixelsInternal() {
		return pixels;
	}
}
