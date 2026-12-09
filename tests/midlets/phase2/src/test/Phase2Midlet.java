/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package test;

import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import javax.microedition.lcdui.game.GameCanvas;
import javax.microedition.lcdui.game.Sprite;
import javax.microedition.lcdui.game.TiledLayer;
import javax.microedition.midlet.MIDlet;
import javax.microedition.midlet.MIDletStateChangeException;
import javax.microedition.rms.RecordComparator;
import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;

import x2me.port.Native;

/**
 * Phase 2 acceptance MIDlet: embedded PNG, text anchors, every drawRegion
 * transform, lcdui.game Sprite/TiledLayer, 2D primitives, RMS persistence and
 * key handling. Deterministic apart from the RMS counter, so a headless run
 * can assert on the framebuffer.
 */
public class Phase2Midlet extends MIDlet {
	private TestCanvas canvas;

	public void startApp() throws MIDletStateChangeException {
		int count = bumpRecordStore();
		Native.log("[TEST] rms=" + count);
		Native.log("[TEST] enum=" + enumerateRecords());
		Native.log("[TEST] appprop=" + getAppProperty("MIDlet-Name")
				+ " profile=" + getAppProperty("MicroEdition-Profile"));
		canvas = new TestCanvas(count, this);
		Display.getDisplay(this).setCurrent(canvas);
		Native.log("[TEST] screen=" + canvas.getWidth() + "x" + canvas.getHeight());
	}

	public void pauseApp() {
	}

	public void destroyApp(boolean unconditional) {
		Native.log("[TEST] destroy");
	}

	private static int bumpRecordStore() {
		RecordStore store = null;
		try {
			store = RecordStore.openRecordStore("progress", true);
			int count = 0;
			if (store.getNumRecords() > 0) {
				byte[] data = store.getRecord(1);
				for (int i = 0; i < data.length; i++) {
					count = (count << 8) | (data[i] & 0xFF);
				}
			}
			count++;
			byte[] encoded = new byte[]{
					(byte) (count >>> 24), (byte) (count >>> 16),
					(byte) (count >>> 8), (byte) count};
			if (store.getNumRecords() > 0) {
				store.setRecord(1, encoded, 0, encoded.length);
			} else {
				store.addRecord(encoded, 0, encoded.length);
			}
			return count;
		} catch (Exception e) {
			Native.log("[TEST] rms-error=" + e);
			return -1;
		} finally {
			if (store != null) {
				try {
					store.closeRecordStore();
				} catch (Exception ignored) {
				}
			}
		}
	}

	private static String enumerateRecords() {
		RecordStore store = null;
		RecordEnumeration enumeration = null;
		try {
			RecordStore.deleteRecordStore("enumtest");
		} catch (Exception ignored) {
		}
		try {
			store = RecordStore.openRecordStore("enumtest", true);
			store.addRecord(new byte[]{3}, 0, 1);
			store.addRecord(new byte[]{1}, 0, 1);
			store.addRecord(new byte[]{2}, 0, 1);
			enumeration = store.enumerateRecords(null, new RecordComparator() {
				public int compare(byte[] a, byte[] b) {
					return (a[0] & 0xFF) - (b[0] & 0xFF);
				}
			}, false);
			int count = 0;
			int ids = 0;
			while (enumeration.hasNextElement()) {
				ids = ids * 10 + enumeration.nextRecordId();
				count++;
			}
			return count + ":" + ids;
		} catch (Exception e) {
			return "error:" + e;
		} finally {
			if (enumeration != null) {
				try {
					enumeration.destroy();
				} catch (Exception ignored) {
				}
			}
			if (store != null) {
				try {
					store.closeRecordStore();
				} catch (Exception ignored) {
				}
			}
		}
	}

	private static final class TestCanvas extends GameCanvas {
		private static final int BG = 0x101040;

		private final Image sprite;
		private final Image arrow;
		private final Sprite gameSprite;
		private final TiledLayer tiles;
		private final int rmsCount;
		private final MIDlet midlet;
		private boolean sawRight;
		private boolean sawFire;
		private int lastKeyState;

		TestCanvas(int rmsCount, MIDlet midlet) {
			super(false);
			this.rmsCount = rmsCount;
			this.midlet = midlet;
			sprite = Image.createImage("/sprite.png");
			arrow = Image.createImage("/arrow.png");
			gameSprite = new Sprite(sprite, 32, 32);
			gameSprite.defineReferencePixel(16, 16);
			gameSprite.setTransform(Sprite.TRANS_ROT90);
			gameSprite.setPosition(6, 96);
			tiles = new TiledLayer(4, 2, sprite, 16, 16);
			for (int y = 0; y < 2; y++) {
				for (int x = 0; x < 4; x++) {
					tiles.setCell(x, y, 1 + ((x + y) % 4));
				}
			}
			tiles.setPosition(100, 96);
		}

		public void paint(Graphics screen) {
			Graphics g = getGraphics();
			drawScene(g);
			flushGraphics();
			super.paint(screen);
		}

		private void drawScene(Graphics g) {
			int w = getWidth();
			int h = getHeight();
			g.setColor(BG);
			g.fillRect(0, 0, w, h);

			Font bold = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_BOLD, Font.SIZE_MEDIUM);
			Font large = Font.getFont(Font.FACE_SYSTEM, Font.STYLE_PLAIN, Font.SIZE_LARGE);
			g.setFont(bold);
			g.setColor(0xFFFFFF);
			g.drawString("X2ME PHASE 2", w / 2, 3, Graphics.HCENTER | Graphics.TOP);
			g.setFont(Font.getDefaultFont());
			g.setColor(0x9FE0FF);
			g.drawString("RMS " + rmsCount, 4, 16, Graphics.LEFT | Graphics.TOP);
			g.drawString("right/bottom", w - 4, h - 4, Graphics.RIGHT | Graphics.BOTTOM);

			g.drawImage(sprite, 4, 30, Graphics.LEFT | Graphics.TOP);

			int[] transforms = {
					Graphics.TRANS_NONE, Graphics.TRANS_MIRROR, Graphics.TRANS_ROT180,
					Graphics.TRANS_ROT90, Graphics.TRANS_ROT270,
					Graphics.TRANS_MIRROR_ROT90, Graphics.TRANS_MIRROR_ROT180,
					Graphics.TRANS_MIRROR_ROT270
			};
			for (int i = 0; i < transforms.length; i++) {
				g.drawRegion(arrow, 0, 0, 16, 16, transforms[i],
						42 + i * 18, 34, Graphics.LEFT | Graphics.TOP);
			}

			g.setColor(0xFFFFFF);
			g.drawRect(3, 29, 34, 34);

			gameSprite.paint(g);
			tiles.paint(g);

			g.setColor(0x00E0E0);
			g.fillArc(42, 70, 44, 22, 0, 270);
			g.setColor(0xE0E000);
			g.fillRoundRect(100, 60, 44, 26, 12, 12);
			g.setColor(0xE040E0);
			g.fillTriangle(170, 60, 210, 86, 150, 86);
			g.setColor(0xFFFFFF);
			g.drawArc(170, 60, 40, 26, 30, 120);

			g.setFont(large);
			g.setColor(0x80FF80);
			g.drawString("OK", 4, 144, Graphics.LEFT | Graphics.BASELINE);
			g.setFont(Font.getDefaultFont());

			g.setColor(0xFFFFFF);
			g.drawLine(4, 150, w - 4, 150);
			g.setStrokeStyle(Graphics.DOTTED);
			g.drawLine(4, 154, w - 4, 154);
			g.setStrokeStyle(Graphics.SOLID);

			g.setClip(4, 160, 100, 20);
			g.setColor(0xFF8000);
			g.fillRect(0, 160, w, 20);
			g.setClip(0, 0, w, h);

			g.translate(4, 190);
			g.setColor(0xC0C0FF);
			g.fillRect(0, 0, 40, 10);
			g.translate(-4, -190);

			int keys = getKeyStates();
			if (keys != 0) {
				lastKeyState = keys;
			}
			if (sawRight) {
				g.setColor(0x00FF00);
				g.fillRect(4, 210, 60, 10);
				g.setColor(0x000000);
				g.drawString("RIGHT", 6, 211, Graphics.LEFT | Graphics.TOP);
			}
			if (sawFire) {
				g.setColor(0xFF3030);
				g.fillRect(70, 210, 60, 10);
				g.setColor(0xFFFFFF);
				g.drawString("FIRE", 76, 211, Graphics.LEFT | Graphics.TOP);
			}
			if (lastKeyState != 0) {
				g.setColor(0xFFFFFF);
				g.drawString("KS " + lastKeyState, 140, 210, Graphics.LEFT | Graphics.TOP);
			}
			g.setColor(0x4040A0);
			g.drawString("keystate " + lastKeyState, 4, 228, Graphics.LEFT | Graphics.TOP);
		}

		protected void keyPressed(int keyCode) {
			if (keyCode == KEY_RIGHT) {
				sawRight = true;
			}
			if (keyCode == KEY_FIRE) {
				sawFire = true;
			}
			Native.log("[TEST] key=" + keyCode);
			if (keyCode == KEY_SOFT_RIGHT) {
				midlet.notifyDestroyed();
			}
		}

		protected void keyReleased(int keyCode) {
			Native.log("[TEST] keyup=" + keyCode);
		}

		protected void keyRepeated(int keyCode) {
			Native.log("[TEST] keyrepeat=" + keyCode);
		}
	}
}
