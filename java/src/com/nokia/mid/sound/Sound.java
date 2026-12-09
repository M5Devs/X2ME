/*
 * Copyright 2017-2020 Nikita Shakarun
 * Copyright 2021-2023 Yury Kharchenko
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * MODIFIED FOR X2ME: implemented on top of the portable MMAPI player and
 * SDL2 mixer instead of Android MediaPlayer/ToneManager.
 */

package com.nokia.mid.sound;

import java.io.ByteArrayInputStream;

import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;
import javax.microedition.media.control.ToneControl;
import javax.microedition.media.control.VolumeControl;

public class Sound {
        public static final int FORMAT_TONE = 1;
        public static final int FORMAT_WAV = 5;

        public static final int SOUND_PLAYING = 0;
        public static final int SOUND_STOPPED = 1;
        public static final int SOUND_UNINITIALIZED = 3;

        private final PlayerListener playerListener = new PlayerListener() {
                public void playerUpdate(Player player, String event, Object data) {
                        if (PlayerListener.STARTED.equals(event)) {
                                postEvent(SOUND_PLAYING);
                        } else if (PlayerListener.STOPPED.equals(event)
                                        || PlayerListener.END_OF_MEDIA.equals(event)) {
                                postEvent(SOUND_STOPPED);
                        } else if (PlayerListener.CLOSED.equals(event)) {
                                postEvent(SOUND_UNINITIALIZED);
                        }
                }
        };

        private SoundListener soundListener;
        private Player player;
        private int state = SOUND_UNINITIALIZED;
        private int gain = 255;

        public Sound(int freq, long duration) {
                if (duration <= 0) {
                        throw new IllegalArgumentException("duration = " + duration);
                }
                if (freq < 0) {
                        throw new IllegalArgumentException("freq = " + freq);
                }
                init(freq, duration);
        }

        public Sound(byte[] data, int type) {
                init(data, type);
        }

        public static int getConcurrentSoundCount(int type) {
                return 1;
        }

        public static int[] getSupportedFormats() {
                return new int[]{FORMAT_TONE, FORMAT_WAV};
        }

        public int getGain() {
                return gain;
        }

        public int getState() {
                return state;
        }

        public void init(int freq, long duration) {
                if (duration <= 0) {
                        throw new IllegalArgumentException("duration = " + duration);
                }
                if (freq < 0) {
                        throw new IllegalArgumentException("freq = " + freq);
                }
                try {
                        closePlayer();
                        byte[] sequence = new byte[]{
                                        1, (byte) frequencyToNote(freq),
                                        (byte) Math.max(1, Math.min(255, duration / 50))
                        };
                        player = Manager.createPlayer(new ByteArrayInputStream(new byte[0]),
                                        "audio/x-tone-seq");
                        player.prefetch();
                        ToneControl tone = (ToneControl) player.getControl("ToneControl");
                        tone.setSequence(sequence);
                        player.addPlayerListener(playerListener);
                        applyGain();
                        state = SOUND_STOPPED;
                } catch (Throwable t) {
                        state = SOUND_UNINITIALIZED;
                }
        }

        public void init(byte[] data, int type) {
                if (data == null) {
                        throw new NullPointerException();
                }
                try {
                        closePlayer();
                        String mime = type == FORMAT_WAV ? "audio/x-wav" : "audio/midi";
                        player = Manager.createPlayer(new ByteArrayInputStream(data), mime);
                        player.addPlayerListener(playerListener);
                        applyGain();
                        state = SOUND_STOPPED;
                } catch (Throwable t) {
                        state = SOUND_UNINITIALIZED;
                }
        }

        public void play(int loop) {
                try {
                        player.setLoopCount(loop == 0 ? -1 : loop);
                        player.prefetch();
                        player.start();
                } catch (Throwable t) {
                        state = SOUND_UNINITIALIZED;
                }
        }

        public void resume() {
                try {
                        player.start();
                } catch (Throwable ignored) {
                }
        }

        public void stop() {
                try {
                        player.stop();
                        state = SOUND_STOPPED;
                } catch (Throwable ignored) {
                }
        }

        public void release() {
                closePlayer();
                state = SOUND_UNINITIALIZED;
        }

        public void setGain(int gain) {
                this.gain = Math.max(0, Math.min(255, gain));
                applyGain();
        }

        public void setSoundListener(SoundListener listener) {
                soundListener = listener;
        }

        private void closePlayer() {
                if (player != null) {
                        try {
                                player.close();
                        } catch (Throwable ignored) {
                        }
                        player = null;
                }
        }

        private void applyGain() {
                if (player == null) {
                        return;
                }
                VolumeControl volume = (VolumeControl) player.getControl("VolumeControl");
                if (volume != null) {
                        volume.setLevel(gain * 100 / 255);
                }
        }

        private void postEvent(int event) {
                state = event;
                if (soundListener != null) {
                        soundListener.soundStateChanged(this, event);
                }
        }

        private static int frequencyToNote(int freq) {
                if (freq <= 0) {
                        return 0;
                }
                int note = (int) Math.round(69 + 12 * Math.log(freq / 440.0) / Math.log(2.0));
                return Math.max(0, Math.min(127, note));
        }
}
