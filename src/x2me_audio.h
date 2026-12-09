/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

#pragma once

#include <cstddef>
#include <cstdint>

namespace x2me {

/**
 * Small software mixer feeding one SDL2 audio device (22050 Hz, mono, S16).
 * Voices are PCM clips; tones and MIDI are rendered to PCM up front so the
 * audio callback stays allocation-free. When no device is available every
 * method degrades to a no-op and returns -1, which keeps games running on
 * headless or audio-less systems.
 */
class AudioMixer {
public:
        bool init();
        void shutdown();
        bool available() const;

        int playPcm(const uint8_t* data, size_t size, bool loop);
        int playTone(int note, int durationMs, int volume);
        int playToneSequence(const uint8_t* data, size_t size, int volume);
        int playMidi(const uint8_t* data, size_t size, bool loop);

        void stop(int voice);
        void setVolume(int voice, int volume);
        bool isPlaying(int voice) const;
        int positionMs(int voice) const;
        void setMasterVolume(int volume);
        int sampleRate() const;

private:
        struct Impl;
        Impl* impl_ = nullptr;
};

AudioMixer& audio();

} // namespace x2me
