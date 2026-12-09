/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

#include "x2me_audio.h"

#include <SDL.h>

#include <algorithm>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <vector>

namespace x2me {
namespace {

constexpr double kPi = 3.14159265358979323846;
constexpr int kRate = 22050;
constexpr int kMaxVoices = 16;
constexpr int kMaxSeconds = 180;

struct Voice {
        int id = 0;
        bool active = false;
        bool loop = false;
        int volume = 80;
        std::vector<int16_t> pcm;
        size_t pos = 0;
};

uint16_t le16(const uint8_t* p)
{
        return static_cast<uint16_t>(p[0] | (p[1] << 8));
}

uint32_t le32(const uint8_t* p)
{
        return static_cast<uint32_t>(p[0]) | (static_cast<uint32_t>(p[1]) << 8)
               | (static_cast<uint32_t>(p[2]) << 16) | (static_cast<uint32_t>(p[3]) << 24);
}

uint32_t be32(const uint8_t* p)
{
        return (static_cast<uint32_t>(p[0]) << 24) | (static_cast<uint32_t>(p[1]) << 16)
               | (static_cast<uint32_t>(p[2]) << 8) | static_cast<uint32_t>(p[3]);
}

uint16_t be16(const uint8_t* p)
{
        return static_cast<uint16_t>((p[0] << 8) | p[1]);
}

int16_t clamp16(double value)
{
        if (value > 32767.0) {
                return 32767;
        }
        if (value < -32768.0) {
                return -32768;
        }
        return static_cast<int16_t>(value);
}

double noteFrequency(int note)
{
        return 440.0 * std::pow(2.0, (note - 69) / 12.0);
}

// ---------------------------------------------------------------------------
// WAV / PCM
// ---------------------------------------------------------------------------

double readSample(const uint8_t* base, int format, int bits, int channels, size_t frame, int channel)
{
        size_t offset;
        if (bits == 8) {
                offset = frame * channels + channel;
                return (base[offset] - 128) / 128.0;
        }
        if (bits == 16) {
                offset = (frame * channels + channel) * 2;
                return static_cast<int16_t>(le16(base + offset)) / 32768.0;
        }
        if (bits == 24) {
                offset = (frame * channels + channel) * 3;
                int32_t v = base[offset] | (base[offset + 1] << 8) | (base[offset + 2] << 16);
                if (v & 0x800000) {
                        v |= ~0xFFFFFF;
                }
                return v / 8388608.0;
        }
        if (bits == 32) {
                offset = (frame * channels + channel) * 4;
                if (format == 3) {
                        float f;
                        uint32_t raw = le32(base + offset);
                        std::memcpy(&f, &raw, sizeof(f));
                        return f;
                }
                int32_t v = static_cast<int32_t>(le32(base + offset));
                return v / 2147483648.0;
        }
        return 0.0;
}

bool loadWav(const uint8_t* data, size_t size, std::vector<int16_t>& out)
{
        if (size < 12 || std::memcmp(data, "RIFF", 4) != 0 || std::memcmp(data + 8, "WAVE", 4) != 0) {
                return false;
        }
        int format = 0;
        int channels = 0;
        int bits = 0;
        uint32_t rate = 0;
        const uint8_t* pcm = nullptr;
        size_t pcmSize = 0;

        size_t pos = 12;
        while (pos + 8 <= size) {
                const uint8_t* id = data + pos;
                uint32_t chunk = le32(data + pos + 4);
                size_t body = pos + 8;
                if (chunk > size - body) {
                        chunk = static_cast<uint32_t>(size - body);
                }
                if (std::memcmp(id, "fmt ", 4) == 0 && chunk >= 16) {
                        format = le16(data + body);
                        channels = le16(data + body + 2);
                        rate = le32(data + body + 4);
                        bits = le16(data + body + 14);
                } else if (std::memcmp(id, "data", 4) == 0) {
                        pcm = data + body;
                        pcmSize = chunk;
                }
                pos = body + chunk + (chunk & 1);
        }

        if (pcm == nullptr || pcmSize == 0 || channels < 1 || channels > 2 || rate == 0) {
                return false;
        }
        if (!((format == 1 && (bits == 8 || bits == 16 || bits == 24 || bits == 32))
              || (format == 3 && bits == 32))) {
                return false;
        }

        const size_t bytesPerFrame = static_cast<size_t>(channels) * bits / 8;
        if (bytesPerFrame == 0) {
                return false;
        }
        const size_t frames = pcmSize / bytesPerFrame;
        if (frames == 0) {
                return false;
        }
        size_t outFrames = static_cast<size_t>(static_cast<uint64_t>(frames) * kRate / rate);
        if (outFrames == 0) {
                outFrames = 1;
        }
        if (outFrames > static_cast<size_t>(kRate) * kMaxSeconds) {
                outFrames = static_cast<size_t>(kRate) * kMaxSeconds;
        }
        out.resize(outFrames);
        for (size_t i = 0; i < outFrames; i++) {
                double srcPos = static_cast<double>(i) * rate / kRate;
                size_t i0 = static_cast<size_t>(srcPos);
                if (i0 >= frames) {
                        i0 = frames - 1;
                }
                size_t i1 = std::min(i0 + 1, frames - 1);
                double frac = srcPos - i0;
                double sum = 0.0;
                for (int ch = 0; ch < channels; ch++) {
                        double s0 = readSample(pcm, format, bits, channels, i0, ch);
                        double s1 = readSample(pcm, format, bits, channels, i1, ch);
                        sum += s0 + (s1 - s0) * frac;
                }
                out[i] = clamp16(sum / channels * 32767.0);
        }
        return true;
}

// ---------------------------------------------------------------------------
// Tones
// ---------------------------------------------------------------------------

void renderTone(std::vector<int16_t>& out, int note, int durationMs, double amplitude)
{
        size_t count = static_cast<size_t>(kRate) * std::max(1, durationMs) / 1000;
        if (count == 0) {
                return;
        }
        size_t start = out.size();
        out.resize(start + count);
        double freq = noteFrequency(note);
        double phase = 0.0;
        double step = 2.0 * kPi * freq / kRate;
        for (size_t i = 0; i < count; i++) {
                double env = 1.0;
                size_t attack = static_cast<size_t>(kRate * 0.005);
                size_t release = static_cast<size_t>(kRate * 0.030);
                if (i < attack && attack > 0) {
                        env = static_cast<double>(i) / attack;
                } else if (count > release && i > count - release) {
                        env = static_cast<double>(count - i) / release;
                }
                double v = (std::sin(phase) + 0.25 * std::sin(phase * 2.0)) * env * amplitude;
                out[start + i] = clamp16(v * 32767.0);
                phase += step;
        }
}

std::vector<int16_t> renderToneSequence(const uint8_t* data, size_t size, int volume)
{
        std::vector<int16_t> out;
        size_t pos = (size > 2 && data[0] <= 3) ? 1 : 0;
        int notes = 0;
        double amplitude = std::max(0, std::min(100, volume)) / 100.0 * 0.35;
        while (pos + 1 < size && notes < 64) {
                int note = data[pos++];
                int units = data[pos++];
                if (note < 0 || note > 127 || units <= 0) {
                        continue;
                }
                renderTone(out, note, units * 50, amplitude);
                notes++;
        }
        if (notes == 0) {
                renderTone(out, 76, 120, amplitude);
        }
        return out;
}

// ---------------------------------------------------------------------------
// MIDI (built-in GM-ish synthesizer, no external soundfont required)
// ---------------------------------------------------------------------------

struct MidiEvent {
        uint64_t tick;
        bool on;
        int note;
        int velocity;
        int program;
        int channel;
};

struct MidiNote {
        size_t start = 0;
        size_t end = 0;
        int note = 0;
        int velocity = 0;
        int program = 0;
};

uint64_t readVlq(const uint8_t* data, size_t size, size_t& pos)
{
        uint64_t value = 0;
        while (pos < size) {
                uint8_t b = data[pos++];
                value = (value << 7) | (b & 0x7F);
                if ((b & 0x80) == 0) {
                        break;
                }
        }
        return value;
}

bool loadMidi(const uint8_t* data, size_t size, std::vector<int16_t>& out)
{
        if (size < 14 || std::memcmp(data, "MThd", 4) != 0) {
                return false;
        }
        uint32_t headerSize = be32(data + 4);
        if (headerSize < 6 || headerSize > size - 8) {
                return false;
        }
        uint16_t format = be16(data + 8);
        uint16_t tracks = be16(data + 10);
        uint16_t division = be16(data + 12);
        if ((format != 0 && format != 1) || tracks == 0 || division == 0 || (division & 0x8000) != 0) {
                return false;
        }

        std::vector<MidiEvent> events;
        std::vector<std::pair<uint64_t, uint32_t>> tempo;
        tempo.push_back({0, 500000});

        size_t pos = 8 + headerSize;
        for (uint16_t track = 0; track < tracks && pos + 8 <= size; track++) {
                if (std::memcmp(data + pos, "MTrk", 4) != 0) {
                        break;
                }
                uint32_t length = be32(data + pos + 4);
                size_t end = pos + 8 + length;
                if (end > size) {
                        end = size;
                }
                size_t p = pos + 8;
                uint64_t tick = 0;
                uint8_t running = 0;
                int program[16];
                for (int i = 0; i < 16; i++) {
                        program[i] = 0;
                }
                while (p < end) {
                        tick += readVlq(data, end, p);
                        if (p >= end) {
                                break;
                        }
                        uint8_t status = data[p];
                        if (status & 0x80) {
                                p++;
                                if (status < 0xF0) {
                                        running = status;
                                }
                        } else {
                                status = running;
                        }
                        if (status == 0) {
                                break;
                        }
                        if (status == 0xFF) {
                                if (p >= end) {
                                        break;
                                }
                                uint8_t type = data[p++];
                                uint64_t len = readVlq(data, end, p);
                                if (type == 0x51 && len >= 3 && p + 2 < end) {
                                        uint32_t us = (data[p] << 16) | (data[p + 1] << 8) | data[p + 2];
                                        tempo.push_back({tick, us});
                                }
                                p += static_cast<size_t>(len);
                                if (type == 0x2F) {
                                        break;
                                }
                                continue;
                        }
                        if (status == 0xF0 || status == 0xF7) {
                                uint64_t len = readVlq(data, end, p);
                                p += static_cast<size_t>(len);
                                continue;
                        }
                        int channel = status & 0x0F;
                        uint8_t kind = status & 0xF0;
                        if (kind == 0xC0 || kind == 0xD0) {
                                if (p < end) {
                                        if (kind == 0xC0) {
                                                program[channel] = data[p];
                                        }
                                        p++;
                                }
                                continue;
                        }
                        if (p + 1 >= end) {
                                break;
                        }
                        int d1 = data[p++];
                        int d2 = data[p++];
                        if (kind == 0x90 && d2 > 0) {
                                events.push_back({tick, true, d1 & 0x7F, d2, program[channel], channel});
                        } else if (kind == 0x80 || (kind == 0x90 && d2 == 0)) {
                                events.push_back({tick, false, d1 & 0x7F, 0, program[channel], channel});
                        }
                }
                pos = end;
        }

        if (events.empty()) {
                return false;
        }
        std::sort(events.begin(), events.end(), [](const MidiEvent& a, const MidiEvent& b) {
                return a.tick < b.tick;
        });
        std::sort(tempo.begin(), tempo.end());

        auto tickToSeconds = [&](uint64_t tick) {
                double seconds = 0.0;
                uint64_t last = 0;
                uint32_t usPerQuarter = 500000;
                for (const auto& change : tempo) {
                        if (change.first > tick) {
                                break;
                        }
                        seconds += static_cast<double>(change.first - last) * usPerQuarter / 1000000.0 / division;
                        last = change.first;
                        usPerQuarter = change.second;
                }
                seconds += static_cast<double>(tick - last) * usPerQuarter / 1000000.0 / division;
                return seconds;
        };

        int startTick[16][128];
        int startProgram[16][128];
        int startVelocity[16][128];
        for (auto& channel : startTick) {
                for (int& value : channel) {
                        value = -1;
                }
        }
        std::vector<MidiNote> notes;
        for (const MidiEvent& event : events) {
                if (event.on) {
                        if (startTick[event.channel][event.note] < 0) {
                                startTick[event.channel][event.note] = static_cast<int>(event.tick);
                                startProgram[event.channel][event.note] = event.program;
                                startVelocity[event.channel][event.note] = event.velocity;
                        }
                } else if (startTick[event.channel][event.note] >= 0) {
                        MidiNote note;
                        note.start = static_cast<size_t>(tickToSeconds(startTick[event.channel][event.note]) * kRate);
                        note.end = static_cast<size_t>(tickToSeconds(event.tick) * kRate);
                        note.note = event.note;
                        note.velocity = startVelocity[event.channel][event.note];
                        note.program = startProgram[event.channel][event.note];
                        if (note.end > note.start) {
                                notes.push_back(note);
                        }
                        startTick[event.channel][event.note] = -1;
                }
        }
        if (notes.empty()) {
                return false;
        }

        size_t total = 0;
        for (const MidiNote& note : notes) {
                total = std::max(total, note.end);
        }
        total += static_cast<size_t>(kRate * 0.2);
        if (total > static_cast<size_t>(kRate) * kMaxSeconds) {
                total = static_cast<size_t>(kRate) * kMaxSeconds;
        }
        std::vector<int32_t> mix(total, 0);
        for (const MidiNote& note : notes) {
                size_t start = std::min(note.start, total);
                size_t end = std::min(note.end, total);
                double freq = noteFrequency(note.note);
                double phase = 0.0;
                double step = 2.0 * kPi * freq / kRate;
                double amp = 0.22 * (note.velocity / 127.0);
                int timbre = note.program % 8;
                size_t release = std::min<size_t>(static_cast<size_t>(kRate * 0.08), (end - start) / 2);
                for (size_t i = start; i < end; i++) {
                        double env = 1.0;
                        size_t attack = static_cast<size_t>(kRate * 0.006);
                        if (i - start < attack) {
                                env = static_cast<double>(i - start) / attack;
                        }
                        if (release > 0 && end - i < release) {
                                env *= static_cast<double>(end - i) / release;
                        }
                        double wave;
                        switch (timbre) {
                        case 1:
                        case 5:
                                wave = std::sin(phase) >= 0 ? 0.7 : -0.7;
                                break;
                        case 2:
                        case 6:
                                wave = 2.0 * std::fmod(phase / (2.0 * kPi), 1.0) - 1.0;
                                break;
                        case 3:
                                wave = std::asin(std::sin(phase)) * (2.0 / kPi);
                                break;
                        default:
                                wave = std::sin(phase) + 0.25 * std::sin(phase * 2.0);
                                break;
                        }
                        mix[i] += static_cast<int32_t>(wave * env * amp * 32767.0);
                        phase += step;
                }
        }

        out.resize(total);
        for (size_t i = 0; i < total; i++) {
                int32_t value = mix[i];
                if (value > 32767) {
                        value = 32767;
                } else if (value < -32768) {
                        value = -32768;
                }
                out[i] = static_cast<int16_t>(value);
        }
        return true;
}

} // namespace

struct AudioMixer::Impl {
        SDL_AudioDeviceID device = 0;
        bool available = false;
        int nextId = 1;
        int master = 80;
        std::vector<Voice> voices;

        static void callback(void* userdata, Uint8* stream, int len);
        void mix(Sint16* out, int frames);
};

void AudioMixer::Impl::mix(Sint16* out, int frames)
{
        std::memset(out, 0, static_cast<size_t>(frames) * sizeof(Sint16));
        for (Voice& voice : voices) {
                if (!voice.active || voice.pcm.empty()) {
                        continue;
                }
                int gain = voice.volume * master;
                for (int i = 0; i < frames; i++) {
                        if (!voice.active) {
                                break;
                        }
                        int32_t sample = out[i] + static_cast<int32_t>(
                                static_cast<int64_t>(voice.pcm[voice.pos]) * gain / 10000);
                        if (sample > 32767) {
                                sample = 32767;
                        } else if (sample < -32768) {
                                sample = -32768;
                        }
                        out[i] = static_cast<Sint16>(sample);
                        voice.pos++;
                        if (voice.pos >= voice.pcm.size()) {
                                if (voice.loop) {
                                        voice.pos = 0;
                                } else {
                                        voice.active = false;
                                }
                        }
                }
        }
}

void AudioMixer::Impl::callback(void* userdata, Uint8* stream, int len)
{
        auto* impl = static_cast<Impl*>(userdata);
        impl->mix(reinterpret_cast<Sint16*>(stream), len / static_cast<int>(sizeof(Sint16)));
}

AudioMixer& audio()
{
        static AudioMixer mixer;
        return mixer;
}

bool AudioMixer::init()
{
        if (impl_ != nullptr) {
                return impl_->available;
        }
        impl_ = new Impl();
        if (SDL_InitSubSystem(SDL_INIT_AUDIO) != 0) {
                std::fprintf(stderr, "[audio] SDL audio unavailable: %s\n", SDL_GetError());
                return false;
        }
        SDL_AudioSpec want{};
        SDL_AudioSpec have{};
        want.freq = kRate;
        want.format = AUDIO_S16SYS;
        want.channels = 1;
        want.samples = 1024;
        want.callback = &Impl::callback;
        want.userdata = impl_;
        impl_->device = SDL_OpenAudioDevice(nullptr, 0, &want, &have, 0);
        if (impl_->device == 0) {
                std::fprintf(stderr, "[audio] SDL_OpenAudioDevice failed: %s\n", SDL_GetError());
                return false;
        }
        impl_->available = true;
        SDL_PauseAudioDevice(impl_->device, 0);
        std::printf("[audio] mixer %d Hz mono driver=%s\n", have.freq,
                    SDL_GetCurrentAudioDriver() ? SDL_GetCurrentAudioDriver() : "none");
        return true;
}

void AudioMixer::shutdown()
{
        if (impl_ == nullptr) {
                return;
        }
        if (impl_->device != 0) {
                SDL_CloseAudioDevice(impl_->device);
        }
        delete impl_;
        impl_ = nullptr;
}

bool AudioMixer::available() const
{
        return impl_ != nullptr && impl_->available;
}

int AudioMixer::sampleRate() const
{
        return kRate;
}

int AudioMixer::playPcm(const uint8_t* data, size_t size, bool loop)
{
        if (!available() || data == nullptr || size == 0) {
                return -1;
        }
        std::vector<int16_t> pcm;
        if (!loadWav(data, size, pcm)) {
                return -1;
        }
        SDL_LockAudioDevice(impl_->device);
        if (impl_->voices.size() >= kMaxVoices) {
                impl_->voices.erase(std::remove_if(impl_->voices.begin(), impl_->voices.end(),
                                                   [](const Voice& v) { return !v.active; }),
                                    impl_->voices.end());
        }
        if (impl_->voices.size() >= kMaxVoices) {
                SDL_UnlockAudioDevice(impl_->device);
                return -1;
        }
        Voice voice;
        voice.id = impl_->nextId++;
        voice.active = true;
        voice.loop = loop;
        voice.pcm = std::move(pcm);
        impl_->voices.push_back(std::move(voice));
        int id = impl_->voices.back().id;
        SDL_UnlockAudioDevice(impl_->device);
        return id;
}

int AudioMixer::playTone(int note, int durationMs, int volume)
{
        if (!available()) {
                return -1;
        }
        if (note < 0 || note > 127 || durationMs <= 0) {
                return -1;
        }
        std::vector<int16_t> pcm;
        renderTone(pcm, note, std::min(durationMs, 60000), std::max(0, std::min(100, volume)) / 100.0 * 0.35);
        SDL_LockAudioDevice(impl_->device);
        Voice voice;
        voice.id = impl_->nextId++;
        voice.active = true;
        voice.pcm = std::move(pcm);
        impl_->voices.push_back(std::move(voice));
        int id = impl_->voices.back().id;
        SDL_UnlockAudioDevice(impl_->device);
        return id;
}

int AudioMixer::playToneSequence(const uint8_t* data, size_t size, int volume)
{
        if (!available() || data == nullptr || size == 0) {
                return -1;
        }
        std::vector<int16_t> pcm = renderToneSequence(data, size, volume);
        if (pcm.empty()) {
                return -1;
        }
        SDL_LockAudioDevice(impl_->device);
        Voice voice;
        voice.id = impl_->nextId++;
        voice.active = true;
        voice.pcm = std::move(pcm);
        impl_->voices.push_back(std::move(voice));
        int id = impl_->voices.back().id;
        SDL_UnlockAudioDevice(impl_->device);
        return id;
}

int AudioMixer::playMidi(const uint8_t* data, size_t size, bool loop)
{
        if (!available() || data == nullptr || size == 0) {
                return -1;
        }
        std::vector<int16_t> pcm;
        if (!loadMidi(data, size, pcm)) {
                SDL_Log("[audio] midi parse failed size=%zu head=%02x%02x%02x%02x", size,
                        data[0], data[1], data[2], data[3]);
                return -1;
        }
        SDL_LockAudioDevice(impl_->device);
        Voice voice;
        voice.id = impl_->nextId++;
        voice.active = true;
        voice.loop = loop;
        voice.pcm = std::move(pcm);
        impl_->voices.push_back(std::move(voice));
        int id = impl_->voices.back().id;
        SDL_UnlockAudioDevice(impl_->device);
        return id;
}

void AudioMixer::stop(int voice)
{
        if (!available() || voice < 0) {
                return;
        }
        SDL_LockAudioDevice(impl_->device);
        for (Voice& item : impl_->voices) {
                if (item.id == voice) {
                        item.active = false;
                        break;
                }
        }
        SDL_UnlockAudioDevice(impl_->device);
}

void AudioMixer::setVolume(int voice, int volume)
{
        if (!available() || voice < 0) {
                return;
        }
        SDL_LockAudioDevice(impl_->device);
        for (Voice& item : impl_->voices) {
                if (item.id == voice) {
                        item.volume = std::max(0, std::min(100, volume));
                        break;
                }
        }
        SDL_UnlockAudioDevice(impl_->device);
}

bool AudioMixer::isPlaying(int voice) const
{
        if (!available() || voice < 0) {
                return false;
        }
        SDL_LockAudioDevice(impl_->device);
        bool playing = false;
        for (const Voice& item : impl_->voices) {
                if (item.id == voice) {
                        playing = item.active;
                        break;
                }
        }
        SDL_UnlockAudioDevice(impl_->device);
        return playing;
}

int AudioMixer::positionMs(int voice) const
{
        if (!available() || voice < 0) {
                return 0;
        }
        SDL_LockAudioDevice(impl_->device);
        int position = 0;
        for (const Voice& item : impl_->voices) {
                if (item.id == voice) {
                        position = static_cast<int>(item.pos * 1000 / kRate);
                        break;
                }
        }
        SDL_UnlockAudioDevice(impl_->device);
        return position;
}

void AudioMixer::setMasterVolume(int volume)
{
        if (impl_ == nullptr) {
                return;
        }
        impl_->master = std::max(0, std::min(100, volume));
}

} // namespace x2me
