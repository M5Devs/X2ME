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

#include "minijvm.h"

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

s32 nativeFillRect(Runtime* runtime, JClass*)
{
	LocalVarItem* vars = runtime->localvar;
	x2me::host().fillRect(localvar_getInt(vars, 0), localvar_getInt(vars, 1),
	                      localvar_getInt(vars, 2), localvar_getInt(vars, 3),
	                      static_cast<uint32_t>(localvar_getInt(vars, 4)));
	return 0;
}

s32 nativeDrawLine(Runtime* runtime, JClass*)
{
	LocalVarItem* vars = runtime->localvar;
	x2me::host().drawLine(localvar_getInt(vars, 0), localvar_getInt(vars, 1),
	                      localvar_getInt(vars, 2), localvar_getInt(vars, 3),
	                      static_cast<uint32_t>(localvar_getInt(vars, 4)));
	return 0;
}

s32 nativeDrawRGB(Runtime* runtime, JClass*)
{
	LocalVarItem* vars = runtime->localvar;
	Instance* array = static_cast<Instance*>(localvar_getRefer(vars, 0));
	if (array == nullptr) {
		return 0;
	}
	const int32_t* pixels = reinterpret_cast<const int32_t*>(jarray_body(array));
	x2me::host().drawRGB(pixels,
	                     localvar_getInt(vars, 1),
	                     localvar_getInt(vars, 2),
	                     localvar_getInt(vars, 3),
	                     localvar_getInt(vars, 4),
	                     localvar_getInt(vars, 5),
	                     localvar_getInt(vars, 6),
	                     localvar_getInt(vars, 7) != 0);
	return 0;
}

s32 nativePresent(Runtime*, JClass*)
{
	x2me::host().present();
	return 0;
}

s32 nativePumpEvents(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::host().pump());
	return 0;
}

s32 nativePollKey(Runtime* runtime, JClass*)
{
	push_int(runtime->stack, x2me::host().takeKey());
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

#define NATIVE(clz, name, sig, fn) {const_cast<c8*>(clz), const_cast<c8*>(name), const_cast<c8*>(sig), fn}

java_native_method kMethods[] = {
		NATIVE("x2me/port/Native", "getScreenWidth", "()I", nativeGetScreenWidth),
		NATIVE("x2me/port/Native", "getScreenHeight", "()I", nativeGetScreenHeight),
		NATIVE("x2me/port/Native", "fillRect", "(IIIII)V", nativeFillRect),
		NATIVE("x2me/port/Native", "drawLine", "(IIIII)V", nativeDrawLine),
		NATIVE("x2me/port/Native", "drawRGB", "([IIIIIIIZ)V", nativeDrawRGB),
		NATIVE("x2me/port/Native", "present", "()V", nativePresent),
		NATIVE("x2me/port/Native", "pumpEvents", "()I", nativePumpEvents),
		NATIVE("x2me/port/Native", "pollKey", "()I", nativePollKey),
		NATIVE("x2me/port/Native", "getTicks", "()J", nativeGetTicks),
		NATIVE("x2me/port/Native", "log", "(Ljava/lang/String;)V", nativeLog),
		NATIVE("x2me/port/Native", "quit", "()V", nativeQuit),
};

#undef NATIVE

} // namespace

void x2me_register_natives(MiniJVM* jvm)
{
	native_reg_lib(jvm, kMethods, sizeof(kMethods) / sizeof(kMethods[0]));
}
