package test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;
import javax.microedition.media.Manager;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;
import javax.microedition.media.control.ToneControl;

import x2me.port.Native;

public final class TestSupport {
        private TestSupport() {
        }

        public static void log(String message) {
                Native.log("[TEST] " + message);
        }

        public static void properties() {
                String[] keys = {
                                "microedition.platform", "microedition.locale",
                                "microedition.encoding", "microedition.profiles",
                                "microedition.configuration"
                };
                for (int i = 0; i < keys.length; i++) {
                        log("prop." + keys[i] + "=" + System.getProperty(keys[i]));
                }
        }

        public static void audio() {
                try {
                        Manager.playTone(72, 80, 80);
                        log("tone=ok");
                } catch (Throwable t) {
                        log("tone-error=" + t);
                }

                PlayerListener listener = new PlayerListener() {
                        public void playerUpdate(Player player, String event, Object data) {
                                log("audio-event=" + event);
                        }
                };

                try {
                        Player player = Manager.createPlayer(new ByteArrayInputStream(wav(120)), "audio/x-wav");
                        player.addPlayerListener(listener);
                        player.realize();
                        player.prefetch();
                        log("wav-state=" + player.getState());
                        log("wav-duration=" + player.getDuration());
                        player.start();
                        log("wav-started=" + player.getState());
                        Thread.sleep(80);
                        player.stop();
                        log("wav-stopped=" + player.getState());
                        player.close();
                        log("wav-closed=" + player.getState());
                } catch (Throwable t) {
                        log("wav-error=" + t);
                }

                try {
                        Player player = Manager.createPlayer(new ByteArrayInputStream(midi()), "audio/midi");
                        player.addPlayerListener(listener);
                        player.prefetch();
                        log("midi-state=" + player.getState());
                        player.start();
                        log("midi-started=" + player.getState());
                        Thread.sleep(80);
                        player.stop();
                        player.close();
                        log("midi=ok");
                } catch (Throwable t) {
                        log("midi-error=" + t);
                }

                try {
                        byte[] sequence = new byte[]{1, 69, 4, 72, 4, 76, 4};
                        Player player = Manager.createPlayer(new ByteArrayInputStream(sequence), "audio/x-tone-seq");
                        ToneControl tone = (ToneControl) player.getControl("ToneControl");
                        tone.setSequence(sequence);
                        log("tone-seq-len=" + tone.getSequence().length);
                        player.prefetch();
                        player.start();
                        Thread.sleep(50);
                        player.stop();
                        player.close();
                        log("tone-seq=ok");
                } catch (Throwable t) {
                        log("tone-seq-error=" + t);
                }

                try {
                        com.nokia.mid.sound.Sound sound = new com.nokia.mid.sound.Sound(440, 120);
                        sound.play(1);
                        Thread.sleep(40);
                        log("nokia-sound-state=" + sound.getState());
                        sound.release();
                        log("nokia-sound=ok");
                } catch (Throwable t) {
                        log("nokia-sound-error=" + t);
                }

                try {
                        byte[] amr = new byte[]{0x23, 0x21, 0x41, 0x4D, 0x52, 0x0A, 0x00};
                        Player player = Manager.createPlayer(new ByteArrayInputStream(amr), "audio/amr");
                        player.prefetch();
                        player.start();
                        log("unsupported-state=" + player.getState());
                        player.close();
                        log("unsupported=ok");
                } catch (Throwable t) {
                        log("unsupported-error=" + t);
                }
        }

        public static byte[] wav(int milliseconds) {
                int samples = 22050 * milliseconds / 1000;
                int dataSize = samples * 2;
                byte[] data = new byte[44 + dataSize];
                put(data, 0, "RIFF");
                le32(data, 4, 36 + dataSize);
                put(data, 8, "WAVE");
                put(data, 12, "fmt ");
                le32(data, 16, 16);
                le16(data, 20, 1);
                le16(data, 22, 1);
                le32(data, 24, 22050);
                le32(data, 28, 44100);
                le16(data, 32, 2);
                le16(data, 34, 16);
                put(data, 36, "data");
                le32(data, 40, dataSize);
                for (int i = 0; i < samples; i++) {
                        short value = (short) (Math.sin(2.0 * Math.PI * 440.0 * i / 22050.0) * 12000);
                        data[44 + i * 2] = (byte) (value & 0xFF);
                        data[44 + i * 2 + 1] = (byte) ((value >> 8) & 0xFF);
                }
                return data;
        }

        public static byte[] midi() {
                byte[] data = new byte[14 + 8 + 12];
                put(data, 0, "MThd");
                be32(data, 4, 6);
                be16(data, 8, 0);
                be16(data, 10, 1);
                be16(data, 12, 96);
                put(data, 14, "MTrk");
                be32(data, 18, 12);
                int p = 22;
                data[p++] = 0;
                data[p++] = (byte) 0x90;
                data[p++] = 60;
                data[p++] = 100;
                data[p++] = 96;
                data[p++] = (byte) 0x80;
                data[p++] = 60;
                data[p++] = 0;
                data[p++] = 0;
                data[p++] = (byte) 0xFF;
                data[p++] = 0x2F;
                data[p] = 0;
                return data;
        }

        private static void put(byte[] data, int offset, String text) {
                for (int i = 0; i < text.length(); i++) {
                        data[offset + i] = (byte) text.charAt(i);
                }
        }

        private static void be16(byte[] data, int offset, int value) {
                data[offset] = (byte) ((value >> 8) & 0xFF);
                data[offset + 1] = (byte) (value & 0xFF);
        }

        private static void be32(byte[] data, int offset, int value) {
                data[offset] = (byte) ((value >> 24) & 0xFF);
                data[offset + 1] = (byte) ((value >> 16) & 0xFF);
                data[offset + 2] = (byte) ((value >> 8) & 0xFF);
                data[offset + 3] = (byte) (value & 0xFF);
        }

        private static void le16(byte[] data, int offset, int value) {
                data[offset] = (byte) (value & 0xFF);
                data[offset + 1] = (byte) ((value >> 8) & 0xFF);
        }

        private static void le32(byte[] data, int offset, int value) {
                data[offset] = (byte) (value & 0xFF);
                data[offset + 1] = (byte) ((value >> 8) & 0xFF);
                data[offset + 2] = (byte) ((value >> 16) & 0xFF);
                data[offset + 3] = (byte) ((value >> 24) & 0xFF);
        }

        public abstract static class QuitCanvas extends Canvas {
                private int frames;

                protected QuitCanvas() {
                }

                protected final void paint(Graphics g) {
                        draw(g);
                        if (++frames > 8) {
                                Native.quit();
                        }
                }

                protected abstract void draw(Graphics g);
        }
}
