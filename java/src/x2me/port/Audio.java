/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package x2me.port;

/** Native audio mixer bridge (SDL2). All calls are safe without a device. */
public final class Audio {
        private Audio() {
        }

        public static native int playPcm(byte[] data, int offset, int length, boolean loop);

        public static native int playTone(int note, int durationMs, int volume);

        public static native int playToneSequence(byte[] data, int offset, int length, int volume);

        public static native int playMidi(byte[] data, int offset, int length, boolean loop);

        public static native void stop(int voice);

        public static native void setVolume(int voice, int volume);

        public static native boolean isPlaying(int voice);

        public static native int positionMs(int voice);

        public static native boolean available();
}
