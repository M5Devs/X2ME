/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

#include "x2me_port.h"
#include "x2me_host.h"
#include "x2me_gl.h"
#include "x2me_audio.h"

#include "stb_image.h"

#include <cstdio>

namespace {

s32 nativeGetScreenWidth(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::host().width());
	return 0;
}

s32 nativeGetScreenHeight(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::host().height());
	return 0;
}

s32 nativePresent(Runtime* runtime, JClass*)
{
	Instance* pixels = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
	if (pixels != nullptr) {
		s32 expected = x2me::host().width() * x2me::host().height();
		if (jarray_length(pixels) == expected) {
			x2me::host().present(reinterpret_cast<const int32_t*>(jarray_body(pixels)),
			                     x2me::host().width(), x2me::host().height());
		}
	}
	return 0;
}

s32 nativePumpEvents(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::host().pump());
	return 0;
}

s32 nativePollKeyEvent(Runtime* runtime, JClass*)
{
	x2me::KeyEvent event{};
	if (x2me::host().takeKey(event)) {
		// Pack type in the high byte, key code in the low 24 bits.
		push_int(runtime->stack, (event.type << 24) | (event.code & 0xFFFFFF));
	} else {
		push_int(runtime->stack, 0);
	}
	return 0;
}

s32 nativePollPointerEvent(Runtime* runtime, JClass*)
{
	x2me::PointerEvent event{};
	if (x2me::host().takePointer(event)) {
		// Pack type in the high byte; x and y fit in 12 bits each.
		push_int(runtime->stack, (event.type << 24)
		         | ((event.y & 0xFFF) << 12) | (event.x & 0xFFF));
	} else {
		push_int(runtime->stack, 0);
	}
	return 0;
}

s32 nativeIsWeb(Runtime* runtime, JClass*)
{
#ifdef __EMSCRIPTEN__
        push_int(runtime->stack, 1);
#else
        push_int(runtime->stack, 0);
#endif
        return 0;
}

s32 nativeGetTicks(Runtime* runtime, JClass*)
{
	push_long(runtime->stack, static_cast<s64>(x2me::host().ticks()));
	return 0;
}

s32 nativeLog(Runtime* runtime, JClass*)
{
	Instance* text = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
	if (text != nullptr) {
		Utf8String* utf8 = utf8_create();
		jstring_2_utf8(text, utf8, runtime);
		std::printf("[JAVA] %s\n", utf8_cstr(utf8));
		std::fflush(stdout);
		utf8_destroy(utf8);
	}
	return 0;
}

s32 nativeQuit(Runtime*, JClass*)
{
	x2me::host().requestQuit();
	return 0;
}

s32 nativeSetTitle(Runtime* runtime, JClass*)
{
	Instance* text = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
	if (text != nullptr) {
		Utf8String* utf8 = utf8_create();
		jstring_2_utf8(text, utf8, runtime);
		x2me::host().setTitle(utf8_cstr(utf8));
		utf8_destroy(utf8);
	}
	return 0;
}

s32 nativeVibrate(Runtime* runtime, JClass*)
{
	x2me::host().vibrate(localvar_getInt(runtime->localvar, 0));
	return 0;
}

s32 nativeDecodeImage(Runtime* runtime, JClass*)
{
	Instance* data = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
	s32 offset = localvar_getInt(runtime->localvar, 1);
	s32 length = localvar_getInt(runtime->localvar, 2);
	if (data == nullptr || offset < 0 || length <= 0) {
		push_ref(runtime->stack, nullptr);
		return 0;
	}
	s32 total = jarray_length(data);
	if (offset > total) {
		push_ref(runtime->stack, nullptr);
		return 0;
	}
	if (length > total - offset) {
		length = total - offset;
	}

	int width = 0;
	int height = 0;
	int channels = 0;
	const auto* bytes = reinterpret_cast<const unsigned char*>(jarray_body(data)) + offset;
	unsigned char* rgba = stbi_load_from_memory(bytes, length, &width, &height, &channels, 4);
	if (rgba == nullptr || width <= 0 || height <= 0
			|| static_cast<long long>(width) * height > 64LL * 1024 * 1024) {
		if (rgba != nullptr) {
			stbi_image_free(rgba);
		}
		push_ref(runtime->stack, nullptr);
		return 0;
	}

	Utf8String* type = utf8_create_c("[I");
	Instance* result = jarray_create_by_type_name(runtime, 2 + width * height, type, runtime->clazz->jloader);
	utf8_destroy(type);
	if (result == nullptr) {
		stbi_image_free(rgba);
		push_ref(runtime->stack, nullptr);
		return 0;
	}

	instance_hold_to_thread(result, runtime);
	auto* out = reinterpret_cast<s32*>(jarray_body(result));
	out[0] = width;
	out[1] = height;
	s32 count = width * height;
	for (s32 i = 0; i < count; i++) {
		uint32_t r = rgba[i * 4 + 0];
		uint32_t g = rgba[i * 4 + 1];
		uint32_t b = rgba[i * 4 + 2];
		uint32_t a = rgba[i * 4 + 3];
		out[2 + i] = static_cast<s32>((a << 24) | (r << 16) | (g << 8) | b);
	}
	stbi_image_free(rgba);
	instance_release_from_thread(result, runtime);
	push_ref(runtime->stack, result);
	return 0;
}

s32 nativeAudioPlayPcm(Runtime* runtime, JClass*)
{
	Instance* data = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
	s32 offset = localvar_getInt(runtime->localvar, 1);
	s32 length = localvar_getInt(runtime->localvar, 2);
	s32 loop = localvar_getInt(runtime->localvar, 3);
	if (data == nullptr || offset < 0 || length <= 0 || offset > jarray_length(data)) {
		push_int(runtime->stack, -1);
		return 0;
	}
	if (length > jarray_length(data) - offset) {
		length = jarray_length(data) - offset;
	}
	const auto* bytes = reinterpret_cast<const uint8_t*>(jarray_body(data)) + offset;
	push_int(runtime->stack, x2me::audio().playPcm(bytes, static_cast<size_t>(length), loop != 0));
	return 0;
}

s32 nativeAudioPlayTone(Runtime* runtime, JClass*)
{
	s32 note = localvar_getInt(runtime->localvar, 0);
	s32 duration = localvar_getInt(runtime->localvar, 1);
	s32 volume = localvar_getInt(runtime->localvar, 2);
	push_int(runtime->stack, x2me::audio().playTone(note, duration, volume));
	return 0;
}

s32 nativeAudioPlayToneSequence(Runtime* runtime, JClass*)
{
	Instance* data = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
	s32 offset = localvar_getInt(runtime->localvar, 1);
	s32 length = localvar_getInt(runtime->localvar, 2);
	s32 volume = localvar_getInt(runtime->localvar, 3);
	if (data == nullptr || offset < 0 || length <= 0 || offset > jarray_length(data)) {
		push_int(runtime->stack, -1);
		return 0;
	}
	if (length > jarray_length(data) - offset) {
		length = jarray_length(data) - offset;
	}
	const auto* bytes = reinterpret_cast<const uint8_t*>(jarray_body(data)) + offset;
	push_int(runtime->stack,
	         x2me::audio().playToneSequence(bytes, static_cast<size_t>(length), volume));
	return 0;
}

s32 nativeAudioPlayMidi(Runtime* runtime, JClass*)
{
	Instance* data = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
	s32 offset = localvar_getInt(runtime->localvar, 1);
	s32 length = localvar_getInt(runtime->localvar, 2);
	s32 loop = localvar_getInt(runtime->localvar, 3);
	if (data == nullptr || offset < 0 || length <= 0 || offset > jarray_length(data)) {
		push_int(runtime->stack, -1);
		return 0;
	}
	if (length > jarray_length(data) - offset) {
		length = jarray_length(data) - offset;
	}
	const auto* bytes = reinterpret_cast<const uint8_t*>(jarray_body(data)) + offset;
	push_int(runtime->stack, x2me::audio().playMidi(bytes, static_cast<size_t>(length), loop != 0));
	return 0;
}

s32 nativeAudioStop(Runtime* runtime, JClass*)
{
	x2me::audio().stop(localvar_getInt(runtime->localvar, 0));
	return 0;
}

s32 nativeAudioSetVolume(Runtime* runtime, JClass*)
{
	x2me::audio().setVolume(localvar_getInt(runtime->localvar, 0),
	                        localvar_getInt(runtime->localvar, 1));
	return 0;
}

s32 nativeAudioIsPlaying(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::audio().isPlaying(localvar_getInt(runtime->localvar, 0)) ? 1 : 0);
	return 0;
}

s32 nativeAudioPositionMs(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::audio().positionMs(localvar_getInt(runtime->localvar, 0)));
	return 0;
}

s32 nativeAudioAvailable(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::audio().available() ? 1 : 0);
	return 0;
}

s32 nativeGLAvailable(Runtime* runtime, JClass*)
{
        push_int(runtime->stack, x2me::gles_available() ? 1 : 0);
        return 0;
}

s32 nativeGLSmokeTest(Runtime* runtime, JClass*)
{
        Instance* pixels = static_cast<Instance*>(localvar_getRefer(runtime->localvar, 0));
        s32 width = localvar_getInt(runtime->localvar, 1);
        s32 height = localvar_getInt(runtime->localvar, 2);
        if (pixels != nullptr && width > 0 && height > 0
                && jarray_length(pixels) >= width * height) {
                int result = x2me::gles_smoke_test(reinterpret_cast<int32_t*>(jarray_body(pixels)),
                                                   width, height);
                push_int(runtime->stack, result);
        } else {
                push_int(runtime->stack, 0);
        }
        return 0;
}

#define NATIVE(name, sig, fn) {const_cast<c8*>("x2me/port/Native"), const_cast<c8*>(name), const_cast<c8*>(sig), fn}
#define GL_NATIVE(name, sig, fn) {const_cast<c8*>("x2me/port/NativeGL"), const_cast<c8*>(name), const_cast<c8*>(sig), fn}

java_native_method kMethods[] = {
		NATIVE("getScreenWidth", "()I", nativeGetScreenWidth),
		NATIVE("getScreenHeight", "()I", nativeGetScreenHeight),
		NATIVE("present", "([I)V", nativePresent),
		NATIVE("pumpEvents", "()I", nativePumpEvents),
		NATIVE("pollKeyEvent", "()I", nativePollKeyEvent),
		NATIVE("pollPointerEvent", "()I", nativePollPointerEvent),
		GL_NATIVE("available", "()Z", nativeGLAvailable),
		GL_NATIVE("smokeTest", "([III)I", nativeGLSmokeTest),
		NATIVE("isWeb", "()Z", nativeIsWeb),
		NATIVE("getTicks", "()J", nativeGetTicks),
		NATIVE("log", "(Ljava/lang/String;)V", nativeLog),
		NATIVE("quit", "()V", nativeQuit),
		NATIVE("setTitle", "(Ljava/lang/String;)V", nativeSetTitle),
		NATIVE("vibrate", "(I)V", nativeVibrate),
		NATIVE("decodeImage", "([BII)[I", nativeDecodeImage),
		NATIVE("audioPlayPcm", "([BIIZ)I", nativeAudioPlayPcm),
		NATIVE("audioPlayTone", "(III)I", nativeAudioPlayTone),
		NATIVE("audioPlayToneSequence", "([BIII)I", nativeAudioPlayToneSequence),
		NATIVE("audioPlayMidi", "([BIIZ)I", nativeAudioPlayMidi),
		NATIVE("audioStop", "(I)V", nativeAudioStop),
		NATIVE("audioSetVolume", "(II)V", nativeAudioSetVolume),
		NATIVE("audioIsPlaying", "(I)Z", nativeAudioIsPlaying),
		NATIVE("audioPositionMs", "(I)I", nativeAudioPositionMs),
		NATIVE("audioAvailable", "()Z", nativeAudioAvailable),
};

#define AUDIO_NATIVE(name, sig, fn) {const_cast<c8*>("x2me/port/Audio"), const_cast<c8*>(name), const_cast<c8*>(sig), fn}

java_native_method kAudioMethods[] = {
		AUDIO_NATIVE("playPcm", "([BIIZ)I", nativeAudioPlayPcm),
		AUDIO_NATIVE("playTone", "(III)I", nativeAudioPlayTone),
		AUDIO_NATIVE("playToneSequence", "([BIII)I", nativeAudioPlayToneSequence),
		AUDIO_NATIVE("playMidi", "([BIIZ)I", nativeAudioPlayMidi),
		AUDIO_NATIVE("stop", "(I)V", nativeAudioStop),
		AUDIO_NATIVE("setVolume", "(II)V", nativeAudioSetVolume),
		AUDIO_NATIVE("isPlaying", "(I)Z", nativeAudioIsPlaying),
		AUDIO_NATIVE("positionMs", "(I)I", nativeAudioPositionMs),
		AUDIO_NATIVE("available", "()Z", nativeAudioAvailable),
};

#undef AUDIO_NATIVE
#undef NATIVE

} // namespace

void x2me_register_natives(MiniJVM* jvm)
{
	native_reg_lib(jvm, kMethods, sizeof(kMethods) / sizeof(kMethods[0]));
	native_reg_lib(jvm, kAudioMethods, sizeof(kAudioMethods) / sizeof(kAudioMethods[0]));
}
