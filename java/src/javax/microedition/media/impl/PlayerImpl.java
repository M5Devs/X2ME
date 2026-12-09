/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

package javax.microedition.media.impl;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.Vector;

import javax.microedition.media.Control;
import javax.microedition.media.MediaException;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;
import javax.microedition.media.control.MIDIControl;
import javax.microedition.media.control.StopTimeControl;
import javax.microedition.media.control.ToneControl;
import javax.microedition.media.control.VolumeControl;

import x2me.port.Audio;

/**
 * Portable MMAPI player. PCM (WAV), MIDI and tone sequences are rendered by
 * the native SDL2 mixer; every other format is accepted but plays silence so
 * games never crash on createPlayer().
 */
public final class PlayerImpl implements Player, VolumeControl, ToneControl, MIDIControl, StopTimeControl {
        private static final int KIND_NONE = 0;
        private static final int KIND_PCM = 1;
        private static final int KIND_MIDI = 2;
        private static final int KIND_TONE = 3;

        private static final Vector ACTIVE = new Vector();

        private final String locator;
        private String contentType;
        private InputStream stream;
        private byte[] data;
        private int kind = -1;
        private int state = UNREALIZED;
        private int voice = -1;
        private int volume = 100;
        private boolean muted;
        private int loopCount = 1;
        private long stopTime = StopTimeControl.RESET;
        private byte[] sequence;
        private int program;
        private int bank;
        private final Vector listeners = new Vector();

        public PlayerImpl(String locator, InputStream stream, String contentType) {
                this.locator = locator;
                this.stream = stream;
                this.contentType = contentType;
        }

        public static void tickAll() {
                for (int i = ACTIVE.size() - 1; i >= 0; i--) {
                        ((PlayerImpl) ACTIVE.elementAt(i)).tick();
                }
        }

        private void tick() {
                if (state != STARTED || voice < 0) {
                        return;
                }
                if (!Audio.isPlaying(voice)) {
                        voice = -1;
                        state = PREFETCHED;
                        notifyListeners(PlayerListener.END_OF_MEDIA, null);
                } else if (stopTime != StopTimeControl.RESET && getMediaTime() >= stopTime) {
                        try {
                                stop();
                        } catch (MediaException ignored) {
                        }
                }
        }

        public void realize() throws MediaException {
                checkClosed();
                if (state == UNREALIZED) {
                        state = REALIZED;
                }
        }

        public void prefetch() throws MediaException {
                checkClosed();
                ensureData();
                if (state == UNREALIZED) {
                        state = REALIZED;
                }
                if (state == REALIZED) {
                        state = PREFETCHED;
                }
        }

        public void start() throws MediaException {
                checkClosed();
                if (state == STARTED) {
                        return;
                }
                if (state < PREFETCHED) {
                        prefetch();
                }
                if (kind == KIND_NONE) {
                        state = STARTED;
                        notifyListeners(PlayerListener.STARTED, new Long(0));
                        return;
                }
                boolean loop = loopCount == -1;
                int id = -1;
                if (kind == KIND_PCM) {
                        id = Audio.playPcm(data, 0, data.length, loop);
                } else if (kind == KIND_MIDI) {
                        id = Audio.playMidi(data, 0, data.length, loop);
                } else if (kind == KIND_TONE) {
                        id = Audio.playToneSequence(data, 0, data.length, muted ? 0 : volume);
                }
                voice = id;
                if (voice < 0) {
                        log("start failed kind=" + kind + " (silent)");
                } else {
                        Audio.setVolume(voice, muted ? 0 : volume);
                }
                state = STARTED;
                ACTIVE.addElement(this);
                notifyListeners(PlayerListener.STARTED, new Long(0));
        }

        public void stop() throws MediaException {
                checkClosed();
                if (state != STARTED) {
                        return;
                }
                if (voice >= 0) {
                        Audio.stop(voice);
                        voice = -1;
                }
                state = PREFETCHED;
                notifyListeners(PlayerListener.STOPPED, new Long(getMediaTime()));
        }

        public void deallocate() throws MediaException {
                checkClosed();
                if (state == STARTED) {
                        stop();
                }
                if (state == PREFETCHED) {
                        state = REALIZED;
                }
        }

        public void close() {
                if (state == CLOSED) {
                        return;
                }
                if (voice >= 0) {
                        Audio.stop(voice);
                        voice = -1;
                }
                state = CLOSED;
                ACTIVE.removeElement(this);
                notifyListeners(PlayerListener.CLOSED, null);
        }

        public void setLoopCount(int count) {
                if (state == STARTED) {
                        throw new IllegalStateException("cannot change loop count while started");
                }
                if (count < -1) {
                        throw new IllegalArgumentException("invalid loop count");
                }
                loopCount = count;
        }

        public long setMediaTime(long now) throws MediaException {
                checkClosed();
                return getMediaTime();
        }

        public long getMediaTime() {
                if (voice >= 0) {
                        return Audio.positionMs(voice);
                }
                return 0;
        }

        public long getDuration() {
                ensureDataQuietly();
                if (kind == KIND_PCM) {
                        return wavDuration(data);
                }
                return TIME_UNKNOWN;
        }

        public int getState() {
                return state;
        }

        public String getContentType() {
                ensureDataQuietly();
                return contentType;
        }

        public void addPlayerListener(PlayerListener listener) {
                if (listener != null && !listeners.contains(listener)) {
                        listeners.addElement(listener);
                }
        }

        public void removePlayerListener(PlayerListener listener) {
                listeners.removeElement(listener);
        }

        public Control getControl(String controlType) {
                if (controlType == null) {
                        return null;
                }
                String name = controlType;
                if (name.indexOf('.') < 0) {
                        name = "javax.microedition.media.control." + name;
                }
                if (name.equals("javax.microedition.media.control.VolumeControl")) {
                        return this;
                }
                if (name.equals("javax.microedition.media.control.ToneControl")) {
                        return this;
                }
                if (name.equals("javax.microedition.media.control.MIDIControl")) {
                        return this;
                }
                if (name.equals("javax.microedition.media.control.StopTimeControl")) {
                        return this;
                }
                return null;
        }

        public Control[] getControls() {
                return new Control[]{this, this, this, this};
        }

        // VolumeControl

        public int setLevel(int level) {
                if (level < 0) {
                        level = 0;
                } else if (level > 100) {
                        level = 100;
                }
                volume = level;
                if (voice >= 0) {
                        Audio.setVolume(voice, muted ? 0 : volume);
                }
                notifyListeners(PlayerListener.VOLUME_CHANGED, new Integer(volume));
                return volume;
        }

        public int getLevel() {
                return volume;
        }

        public boolean setMute(boolean mute) {
                muted = mute;
                if (voice >= 0) {
                        Audio.setVolume(voice, muted ? 0 : volume);
                }
                return muted;
        }

        public boolean isMuted() {
                return muted;
        }

        // ToneControl

        public void setSequence(byte[] sequence) {
                this.sequence = sequence == null ? null : (byte[]) sequence.clone();
                if (kind == KIND_TONE && sequence != null) {
                        data = this.sequence;
                }
        }

        public byte[] getSequence() {
                return sequence == null ? null : (byte[]) sequence.clone();
        }

        // MIDIControl

        public boolean isBankQuerySupported() {
                return false;
        }

        public int[] getBankList(boolean custom) {
                return null;
        }

        public int[] getProgramList(int bank) {
                return null;
        }

        public String getProgramName(int bank, int program) {
                return null;
        }

        public String getKeyName(int bank, int program, int key) {
                return null;
        }

        public void setProgram(int bank, int program, boolean custom) {
                this.bank = bank;
                this.program = program;
        }

        public int getProgram() {
                return program;
        }

        public int getBank() {
                return bank;
        }

        public void setBank(int bank, boolean custom) {
                this.bank = bank;
        }

        public void setVolume(int level) {
                setLevel(level);
        }

        public void noteOn(int key, int velocity) {
        }

        public void noteOff(int key) {
        }

        public void setChannelVolume(int channel, int level) {
        }

        public void shortMidiEvent(int type, int data1, int data2) {
        }

        public int longMidiEvent(byte[] data, int offset, int length) {
                return 0;
        }

        // StopTimeControl

        public void setStopTime(long stopTime) {
                this.stopTime = stopTime;
        }

        public long getStopTime() {
                return stopTime;
        }

        private void checkClosed() throws MediaException {
                if (state == CLOSED) {
                        throw new MediaException("player is closed");
                }
        }

        private void ensureData() throws MediaException {
                ensureDataQuietly();
                if (data == null) {
                        throw new MediaException("cannot read media: " + locator);
                }
        }

        private void ensureDataQuietly() {
                if (kind >= 0) {
                        return;
                }
                try {
                        if (data == null) {
                                if (stream != null) {
                                        data = readAll(stream);
                                } else if (locator != null) {
                                        data = readLocator(locator);
                                }
                        }
                } catch (Exception e) {
                        log("read failed: " + e);
                        data = null;
                }
                if (data == null) {
                        kind = KIND_NONE;
                        return;
                }
                String type = contentType;
                if (type == null) {
                        type = detectType(data, locator);
                        contentType = type;
                }
                if (isWav(data, type)) {
                        kind = KIND_PCM;
                        contentType = type != null ? type : "audio/x-wav";
                } else if (isMidi(data, type)) {
                        kind = KIND_MIDI;
                        contentType = type != null ? type : "audio/midi";
                } else if (isTone(type, locator)) {
                        kind = KIND_TONE;
                        contentType = type != null ? type : "audio/x-tone-seq";
                } else {
                        kind = KIND_NONE;
                        log("unsupported content type=" + type + " locator=" + locator + " (silent)");
                }
        }

        private static byte[] readLocator(String locator) throws Exception {
                String path = locator;
                if (path.startsWith("file:")) {
                        path = path.substring(5);
                        if (path.startsWith("//")) {
                                path = path.substring(2);
                        }
                } else if (path.startsWith("http:") || path.startsWith("https:")) {
                        return null;
                } else if (path.startsWith("resource:")) {
                        path = path.substring(9);
                }
                if (path.startsWith("/")) {
                        InputStream in = PlayerImpl.class.getResourceAsStream(path);
                        if (in != null) {
                                return readAll(in);
                        }
                }
                InputStream in = new FileInputStream(path);
                try {
                        return readAll(in);
                } finally {
                        in.close();
                }
        }

        private static byte[] readAll(InputStream in) throws Exception {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int read;
                while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                }
                return out.toByteArray();
        }

        private static String detectType(byte[] data, String locator) {
                if (isWav(data, null)) {
                        return "audio/x-wav";
                }
                if (isMidi(data, null)) {
                        return "audio/midi";
                }
                String lower = locator == null ? "" : locator.toLowerCase();
                if (lower.endsWith(".wav")) {
                        return "audio/x-wav";
                }
                if (lower.endsWith(".mid") || lower.endsWith(".midi")) {
                        return "audio/midi";
                }
                if (lower.endsWith(".ott") || lower.endsWith(".tone")) {
                        return "audio/x-tone-seq";
                }
                if (lower.endsWith(".amr")) {
                        return "audio/amr";
                }
                if (lower.endsWith(".mp3")) {
                        return "audio/mpeg";
                }
                return "application/octet-stream";
        }

        private static boolean isWav(byte[] data, String type) {
                if (type != null && type.indexOf("wav") >= 0) {
                        return true;
                }
                return data != null && data.length >= 12
                                && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
                                && data[8] == 'W' && data[9] == 'A' && data[10] == 'V' && data[11] == 'E';
        }

        private static boolean isMidi(byte[] data, String type) {
                if (type != null && (type.indexOf("midi") >= 0 || type.indexOf("mid") >= 0)) {
                        return true;
                }
                return data != null && data.length >= 4
                                && data[0] == 'M' && data[1] == 'T' && data[2] == 'h' && data[3] == 'd';
        }

        private static boolean isTone(String type, String locator) {
                if (type != null && (type.indexOf("tone") >= 0 || type.indexOf("ott") >= 0)) {
                        return true;
                }
                return locator != null && (locator.endsWith(".ott") || locator.endsWith(".tone"));
        }

        private static long wavDuration(byte[] data) {
                if (data == null) {
                        return TIME_UNKNOWN;
                }
                int pos = 12;
                int byteRate = 0;
                int dataSize = 0;
                while (pos + 8 <= data.length) {
                        int size = (data[pos + 4] & 0xFF) | ((data[pos + 5] & 0xFF) << 8)
                                        | ((data[pos + 6] & 0xFF) << 16) | ((data[pos + 7] & 0xFF) << 24);
                        if (data[pos] == 'f' && data[pos + 1] == 'm' && data[pos + 2] == 't') {
                                byteRate = (data[pos + 8 + 8] & 0xFF) | ((data[pos + 8 + 9] & 0xFF) << 8)
                                                | ((data[pos + 8 + 10] & 0xFF) << 16)
                                                | ((data[pos + 8 + 11] & 0xFF) << 24);
                        } else if (data[pos] == 'd' && data[pos + 1] == 'a' && data[pos + 2] == 't'
                                        && data[pos + 3] == 'a') {
                                dataSize = size;
                        }
                        pos += 8 + size + (size & 1);
                }
                if (byteRate <= 0 || dataSize <= 0) {
                        return TIME_UNKNOWN;
                }
                return (long) dataSize * 1000L / byteRate;
        }

        private void notifyListeners(String event, Object value) {
                for (int i = 0; i < listeners.size(); i++) {
                        try {
                                ((PlayerListener) listeners.elementAt(i)).playerUpdate(this, event, value);
                        } catch (Throwable t) {
                                log("listener failed: " + t);
                        }
                }
        }

        private static void log(String message) {
                x2me.port.Native.log("[audio] " + message);
        }
}
