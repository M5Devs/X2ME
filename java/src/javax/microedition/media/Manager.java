/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package javax.microedition.media;

import java.io.IOException;
import java.io.InputStream;

import javax.microedition.media.impl.PlayerImpl;

import x2me.port.Audio;

public final class Manager {
        public static final String TONE_DEVICE_LOCATOR = "device://tone";

        private Manager() {
        }

        public static Player createPlayer(String locator) throws IOException, MediaException {
                if (locator == null) {
                        throw new IllegalArgumentException("locator is null");
                }
                return new PlayerImpl(locator, null, null);
        }

        public static Player createPlayer(InputStream stream, String type) throws IOException, MediaException {
                if (stream == null) {
                        throw new IllegalArgumentException("stream is null");
                }
                return new PlayerImpl(null, stream, type);
        }

        public static Player createPlayer(DataSource source) throws IOException, MediaException {
                if (source == null) {
                        throw new IllegalArgumentException("source is null");
                }
                return new PlayerImpl(source.getLocator(), source.getStream(), source.getContentType());
        }

        public static void playTone(int note, int duration, int volume) throws MediaException {
                if (note < 0 || note > 127) {
                        throw new IllegalArgumentException("note out of range");
                }
                if (duration <= 0) {
                        throw new IllegalArgumentException("duration must be positive");
                }
                if (volume < 0 || volume > 100) {
                        throw new IllegalArgumentException("volume out of range");
                }
                int voice = Audio.playTone(note, duration, volume);
                if (voice < 0) {
                        x2me.port.Native.log("[audio] playTone " + note + " (" + duration + " ms) silent");
                        return;
                }
                x2me.port.Native.log("[audio] playTone " + note + " " + duration + "ms volume=" + volume);
                try {
                        Thread.sleep(Math.min(duration, 250));
                } catch (InterruptedException ignored) {
                }
        }
}
