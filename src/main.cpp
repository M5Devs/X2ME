/*
 * X2ME - cross-platform J2ME emulator
 * Copyright (C) 2026 The X2ME Contributors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 */

#include "x2me_host.h"
#include "x2me_port.h"

#include "miniz_wrapper.h"

#include <SDL.h>

#include <algorithm>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <string>
#include <vector>

#ifdef __EMSCRIPTEN__
#include <emscripten.h>
#endif

#ifndef X2ME_DEFAULT_BOOT_JAR
#define X2ME_DEFAULT_BOOT_JAR "build/jars/minijvm_rt.jar"
#endif
#ifndef X2ME_DEFAULT_APP_JAR
#define X2ME_DEFAULT_APP_JAR "build/jars/x2me.jar"
#endif
#ifndef X2ME_VERSION
#define X2ME_VERSION "0.1.0-phase4"
#endif

namespace {

#ifdef __EMSCRIPTEN__
/* The page sets Module.x2meScreenSize from ?size= before x2me.js runs, so the
 * host is created at the final geometry instead of resizing right after init. */
EM_JS(int, x2meWebScreenHint, (), {
	if (typeof Module === 'undefined' || !Module.x2meScreenSize) {
		return 0;
	}
	var size = Module.x2meScreenSize;
	if (!size || size.length < 2) {
		return 0;
	}
	return ((size[0] & 0xFFFF) << 16) | (size[1] & 0xFFFF);
});
#endif

struct Options {
	std::string boot_jar = X2ME_DEFAULT_BOOT_JAR;
	std::string app_jar = X2ME_DEFAULT_APP_JAR;
	std::string suite_jar;
	std::string jad;
	std::string midlet;
	std::string screenshot;
	int width = 240;
	int height = 320;
	bool size_explicit = false;
	int frames = 0;
	int fps = 60;
	bool help = false;
	bool version = false;
	bool boot_explicit = false;
	bool app_explicit = false;
};

void printUsage()
{
	std::printf(
			"X2ME %s - cross-platform J2ME emulator\n"
			"\n"
			"Usage: x2me [game.jar] [options]\n"
			"  --jad <path>        MIDlet descriptor (optional, merged over the manifest)\n"
			"  --midlet <n|class>  1-based MIDlet-<n> index or a class name\n"
			"  --boot-jar <path>   miniJVM bootstrap library (minijvm_rt.jar)\n"
			"  --app-jar <path>    X2ME Java classes (x2me.jar)\n"
			"  --width <px>        framebuffer width (default 240)\n"
			"  --height <px>       framebuffer height (default 320)\n"
			"  --fps <n>           frame pacing target (default 60)\n"
			"  --frames <n>        exit after n host frames (headless CI)\n"
			"  --inject <script>   inject keys, e.g. \"5:d:-4,10:u:-4\" (d/u/r)\n"
			"  --pointer <script>  inject pointers, e.g. \"2:d:40:60,4:m:80:120,6:u:80:120\"\n"
			"  --screenshot <path> write the last frame as BMP\n"
			"  --version           print version and exit\n"
			"  --help, -h          show this help\n"
			"\n"
			"Without a game.jar the built-in com.example.poc.PocMidlet runs.\n"
			"Drag a .jar onto the executable (or pass its path) to boot it.\n"
			"Environment: X2ME_BOOT_JAR, X2ME_APP_JAR, X2ME_MAX_FRAMES, X2ME_SCREENSHOT\n",
			X2ME_VERSION);
}

void printVersion()
{
	std::printf("X2ME %s\n", X2ME_VERSION);
}

bool parseInject(const std::string& script)
{
	if (script.empty()) {
		return true;
	}
	size_t start = 0;
	while (start <= script.size()) {
		size_t end = script.find(',', start);
		if (end == std::string::npos) {
			end = script.size();
		}
		std::string item = script.substr(start, end - start);
		start = end + 1;
		if (item.empty()) {
			continue;
		}
		size_t c1 = item.find(':');
		size_t c2 = c1 == std::string::npos ? std::string::npos : item.find(':', c1 + 1);
		if (c1 == std::string::npos || c2 == std::string::npos) {
			std::fprintf(stderr, "[X2ME] bad --inject item: %s\n", item.c_str());
			return false;
		}
		try {
			int frame = std::stoi(item.substr(0, c1));
			std::string type = item.substr(c1 + 1, c2 - c1 - 1);
			int code = std::stoi(item.substr(c2 + 1));
			int type_id = type == "d" ? x2me::kKeyDown
			              : type == "u" ? x2me::kKeyUp
			              : type == "r" ? x2me::kKeyRepeat : 0;
			if (type_id == 0 || frame < 0) {
				std::fprintf(stderr, "[X2ME] bad --inject item: %s\n", item.c_str());
				return false;
			}
			x2me::host().addInjectedKey(frame, type_id, code);
		} catch (...) {
			std::fprintf(stderr, "[X2ME] bad --inject item: %s\n", item.c_str());
			return false;
		}
	}
	return true;
}

bool parsePointerInject(const std::string& script)
{
        if (script.empty()) {
                return true;
        }
        size_t start = 0;
        while (start <= script.size()) {
                size_t end = script.find(',', start);
                if (end == std::string::npos) {
                        end = script.size();
                }
                std::string item = script.substr(start, end - start);
                start = end + 1;
                if (item.empty()) {
                        continue;
                }
                size_t c1 = item.find(':');
                size_t c2 = c1 == std::string::npos ? std::string::npos : item.find(':', c1 + 1);
                size_t c3 = c2 == std::string::npos ? std::string::npos : item.find(':', c2 + 1);
                if (c1 == std::string::npos || c2 == std::string::npos || c3 == std::string::npos) {
                        std::fprintf(stderr, "[X2ME] bad --pointer item: %s\n", item.c_str());
                        return false;
                }
                try {
                        int frame = std::stoi(item.substr(0, c1));
                        std::string type = item.substr(c1 + 1, c2 - c1 - 1);
                        int x = std::stoi(item.substr(c2 + 1, c3 - c2 - 1));
                        int y = std::stoi(item.substr(c3 + 1));
                        int type_id = type == "d" ? x2me::kPointerDown
                                      : type == "u" ? x2me::kPointerUp
                                      : type == "m" ? x2me::kPointerMove : 0;
                        if (type_id == 0 || frame < 0 || x < 0 || y < 0) {
                                std::fprintf(stderr, "[X2ME] bad --pointer item: %s\n", item.c_str());
                                return false;
                        }
                        x2me::host().addInjectedPointer(frame, type_id, x, y);
                } catch (...) {
                        std::fprintf(stderr, "[X2ME] bad --pointer item: %s\n", item.c_str());
                        return false;
                }
        }
        return true;
}

bool parseArgs(int argc, char** argv, Options& options)
{
	if (const char* value = std::getenv("X2ME_BOOT_JAR")) {
		options.boot_jar = value;
		options.boot_explicit = true;
	}
	if (const char* value = std::getenv("X2ME_APP_JAR")) {
		options.app_jar = value;
		options.app_explicit = true;
	}
	if (const char* value = std::getenv("X2ME_MAX_FRAMES")) {
		options.frames = std::atoi(value);
	}
	if (const char* value = std::getenv("X2ME_SCREENSHOT")) {
		options.screenshot = value;
	}

	for (int i = 1; i < argc; i++) {
		std::string arg = argv[i];
		auto next = [&](const char* name) -> const char* {
			if (i + 1 >= argc) {
				std::fprintf(stderr, "[X2ME] missing value for %s\n", name);
				return nullptr;
			}
			return argv[++i];
		};
		if (arg == "--help" || arg == "-h") {
			options.help = true;
		} else if (arg == "--version") {
			options.version = true;
		} else if (arg == "--boot-jar") {
			const char* value = next("--boot-jar");
			if (value == nullptr) return false;
			options.boot_jar = value;
			options.boot_explicit = true;
		} else if (arg == "--app-jar") {
			const char* value = next("--app-jar");
			if (value == nullptr) return false;
			options.app_jar = value;
			options.app_explicit = true;
		} else if (arg == "--jad") {
			const char* value = next("--jad");
			if (value == nullptr) return false;
			options.jad = value;
		} else if (arg == "--midlet") {
			const char* value = next("--midlet");
			if (value == nullptr) return false;
			options.midlet = value;
		} else if (arg == "--width") {
			const char* value = next("--width");
			if (value == nullptr) return false;
			options.width = std::atoi(value);
			options.size_explicit = true;
		} else if (arg == "--height") {
			const char* value = next("--height");
			if (value == nullptr) return false;
			options.height = std::atoi(value);
			options.size_explicit = true;
		} else if (arg == "--frames") {
			const char* value = next("--frames");
			if (value == nullptr) return false;
			options.frames = std::atoi(value);
		} else if (arg == "--fps") {
			const char* value = next("--fps");
			if (value == nullptr) return false;
			options.fps = std::atoi(value);
		} else if (arg == "--screenshot") {
			const char* value = next("--screenshot");
			if (value == nullptr) return false;
			options.screenshot = value;
		} else if (arg == "--inject") {
			const char* value = next("--inject");
			if (value == nullptr) return false;
			if (!parseInject(value)) return false;
		} else if (arg == "--pointer") {
			const char* value = next("--pointer");
			if (value == nullptr) return false;
			if (!parsePointerInject(value)) return false;
		} else if (!arg.empty() && arg[0] == '-') {
			std::fprintf(stderr, "[X2ME] unknown option: %s\n", arg.c_str());
			return false;
		} else if (options.suite_jar.empty()) {
			options.suite_jar = arg;
		} else {
			std::fprintf(stderr, "[X2ME] unexpected argument: %s\n", arg.c_str());
			return false;
		}
	}
	if (options.width <= 0 || options.height <= 0) {
		std::fprintf(stderr, "[X2ME] invalid framebuffer size %dx%d\n", options.width, options.height);
		return false;
	}
	if (options.fps < 1 || options.fps > 1000) {
		std::fprintf(stderr, "[X2ME] invalid fps: %d\n", options.fps);
		return false;
	}
	return true;
}

bool fileReadable(const std::string& path)
{
	FILE* file = std::fopen(path.c_str(), "rb");
	if (file == nullptr) {
		return false;
	}
	std::fclose(file);
	return true;
}


std::string executableBasePath()
{
	char* base = SDL_GetBasePath();
	if (base == nullptr) {
		return {};
	}
	std::string path(base);
	SDL_free(base);
	if (!path.empty() && path.back() != '/' && path.back() != '\\') {
		path += '/';
	}
	return path;
}

std::string fileName(const std::string& path)
{
	size_t slash = path.find_last_of("/\\");
	return slash == std::string::npos ? path : path.substr(slash + 1);
}

/* MIDP never standardised a screen-size key, so vendors each invented one.
 * Games that only lay out correctly on their target resolution (2048 is
 * 320x240, most Nokia titles are 240x320) advertise it this way. */
const char* const kScreenSizeKeys[] = {
	"X2ME-Screen-Size", "Screen-Size", "MIDlet-Screen-Size", "Nokia-Screen-Size",
	"LGE-Screen-Size", "Samsung-Screen-Size", "Motorola-Screen-Size",
	"SonyEricsson-Screen-Size", "SIE-Screen-Size", "Device-Screen-Size",
};

bool parseScreenSizeValue(const std::string& value, int& width, int& height)
{
	int w = 0;
	int h = 0;
	if (std::sscanf(value.c_str(), "%dx%d", &w, &h) != 2
	    && std::sscanf(value.c_str(), "%d %d", &w, &h) != 2
	    && std::sscanf(value.c_str(), "%d*%d", &w, &h) != 2) {
		return false;
	}
	if (w < 64 || h < 64 || w > 4096 || h > 4096) {
		return false;
	}
	width = w;
	height = h;
	return true;
}

std::string findProperty(const std::string& text, const char* key)
{
	std::string unfolded;
	unfolded.reserve(text.size());
	for (size_t i = 0; i < text.size(); i++) {
		if (text[i] == '\n' && i + 1 < text.size() && text[i + 1] == ' ') {
			i++; // manifest wraps long values onto continuation lines
			continue;
		}
		unfolded.push_back(text[i]);
	}
	const size_t key_len = std::strlen(key);
	size_t line = 0;
	while (line < unfolded.size()) {
		size_t end = unfolded.find('\n', line);
		if (end == std::string::npos) {
			end = unfolded.size();
		}
		size_t colon = unfolded.find(':', line);
		if (colon != std::string::npos && colon < end && colon - line == key_len
		    && unfolded.compare(line, key_len, key) == 0) {
			size_t value_start = colon + 1;
			while (value_start < end && unfolded[value_start] == ' ') {
				value_start++;
			}
			return unfolded.substr(value_start, end - value_start);
		}
		line = end + 1;
	}
	return {};
}

bool screenSizeFromProperties(const std::string& text, int& width, int& height, std::string& source)
{
	for (const char* key : kScreenSizeKeys) {
		std::string value = findProperty(text, key);
		if (!value.empty() && parseScreenSizeValue(value, width, height)) {
			source = key;
			return true;
		}
	}
	return false;
}

bool readTextFile(const std::string& path, std::string& out)
{
	FILE* file = std::fopen(path.c_str(), "rb");
	if (file == nullptr) {
		return false;
	}
	char buffer[4096];
	size_t n = 0;
	out.clear();
	while ((n = std::fread(buffer, 1, sizeof(buffer), file)) > 0) {
		out.append(buffer, n);
	}
	std::fclose(file);
	return true;
}

bool screenSizeFromJad(const std::string& jad, int& width, int& height, std::string& source)
{
	std::string text;
	if (jad.empty() || !readTextFile(jad, text)) {
		return false;
	}
	return screenSizeFromProperties(text, width, height, source);
}

bool screenSizeFromJar(const std::string& jar, int& width, int& height, std::string& source)
{
	if (jar.empty()) {
		return false;
	}
	ByteBuf* buf = bytebuf_create(0);
	if (buf == nullptr) {
		return false;
	}
	bool found = false;
	if (zip_loadfile(jar.c_str(), "META-INF/MANIFEST.MF", buf) == 0 && buf->buf != nullptr) {
		std::string text(buf->buf, buf->wp);
		found = screenSizeFromProperties(text, width, height, source);
	}
	bytebuf_destroy(buf);
	return found;
}

/* JAD wins over the jar manifest; --width/--height always win. */
void applyScreenSizeHint(Options& options)
{
	if (options.size_explicit || options.suite_jar.empty()) {
		return;
	}
	int width = 0;
	int height = 0;
	std::string source;
	if (!screenSizeFromJad(options.jad, width, height, source)
	    && !screenSizeFromJar(options.suite_jar, width, height, source)) {
		return;
	}
	options.width = width;
	options.height = height;
	std::printf("[X2ME] screen %dx%d from %s\n", width, height, source.c_str());
}

std::string resolveRuntimeFile(const std::string& requested, const std::string& name)
{
#ifdef __EMSCRIPTEN__
	return requested;
#else
	const std::string base = executableBasePath();
	const char* candidates[] = {
		"",
		"jars/",
		"share/x2me/",
		"../share/x2me/",
		"../jars/",
		"../lib/x2me/",
		"../Resources/",
		"resources/",
	};
	// Prefer files beside the executable so a copied package never picks
	// up the absolute build-tree path recorded at compile time.
	if (!base.empty()) {
		for (const char* dir : candidates) {
			std::string candidate = base + dir + name;
			if (fileReadable(candidate)) {
				return candidate;
			}
		}
	}
	return requested;
#endif
}

void resolveRuntimePaths(Options& options)
{
	if (!options.boot_explicit) {
		options.boot_jar = resolveRuntimeFile(options.boot_jar, "minijvm_rt.jar");
	}
	if (!options.app_explicit) {
		options.app_jar = resolveRuntimeFile(options.app_jar, "x2me.jar");
	}
}

#ifdef __EMSCRIPTEN__
MiniJVM* g_web_jvm = nullptr;
Options g_web_options;

bool bootWebJvm(const std::string& jar, const std::string& jad, const std::string& midlet, int fps)
{
	if (g_web_jvm != nullptr) {
		call_method(g_web_jvm, const_cast<char*>("x2me.Launcher"),
		            const_cast<char*>("stop"), const_cast<char*>("()V"), nullptr);
		/* jvm_destroy() stops every live thread before it waits, so a game
		   loop parked in sleep/wait cannot keep the old VM's worker alive
		   after the user loads another jar. */
		jvm_destroy(g_web_jvm);
		g_web_jvm = nullptr;
	}
	MiniJVM* jvm = jvm_create();
	if (jvm == nullptr) {
		std::fprintf(stderr, "[X2ME] jvm_create failed\n");
		return false;
	}
	jvm->startup_dir = utf8_create_c("./");
	jvm->max_heap_size = 64 * 1024 * 1024;
	jvm->max_vm_memory = 192 * 1024 * 1024;

	std::string classpath = g_web_options.app_jar;
	if (!jar.empty()) {
		classpath += PATHSEPARATOR;
		classpath += jar;
	}
	if (jvm_init(jvm, const_cast<char*>(g_web_options.boot_jar.c_str()),
	             const_cast<char*>(classpath.c_str())) != 0) {
		std::fprintf(stderr, "[X2ME] jvm_init failed\n");
		jvm_destroy(jvm);
		return false;
	}
	x2me_register_natives(jvm);

	std::string fps_string = std::to_string(fps);
	ArrayList* java_args = arraylist_create(0);
	arraylist_push_back(java_args, const_cast<char*>(jar.c_str()));
	arraylist_push_back(java_args, const_cast<char*>(jad.c_str()));
	arraylist_push_back(java_args, const_cast<char*>(midlet.c_str()));
	arraylist_push_back(java_args, const_cast<char*>(fps_string.c_str()));
	s32 status = call_main(jvm, const_cast<char*>("x2me.Launcher"), java_args);
	arraylist_destroy(java_args);
	if (status == RUNTIME_STATUS_EXCEPTION || status == RUNTIME_STATUS_ERROR) {
		std::fprintf(stderr, "[X2ME] launcher failed (status %d)\n", status);
		jvm_destroy(jvm);
		return false;
	}
	g_web_jvm = jvm;
	return true;
}

void webFrame(void*)
{
	static int calls = 0;
	if (calls < 3) {
		std::printf("[X2ME] webFrame call %d\n", calls + 1);
	}
	calls++;
	if (g_web_jvm == nullptr) {
		return;
	}
	s32 status = call_method(g_web_jvm, const_cast<char*>("x2me.Launcher"),
	                         const_cast<char*>("frame"), const_cast<char*>("()V"), nullptr);
	if (status == RUNTIME_STATUS_EXCEPTION || status == RUNTIME_STATUS_ERROR) {
		std::fprintf(stderr, "[X2ME] frame failed (status %d)\n", status);
		x2me::host().requestQuit();
	}
	/* Frames painted by a Java Thread are uploaded here, on the thread that
	 * owns the WebGL context. */
	x2me::host().flushPendingPresent();
	if (x2me::host().quitRequested()) {
		call_method(g_web_jvm, const_cast<char*>("x2me.Launcher"),
		            const_cast<char*>("stop"), const_cast<char*>("()V"), nullptr);
		emscripten_cancel_main_loop();
		g_web_jvm = nullptr;
		x2me::host().shutdown();
	}
}

extern "C" EMSCRIPTEN_KEEPALIVE int x2me_boot_jar(const char* jar, const char* jad, const char* midlet)
{
	x2me::host().resetQuit();
	return bootWebJvm(jar == nullptr ? "" : jar, jad == nullptr ? "" : jad,
	                  midlet == nullptr ? "" : midlet, g_web_options.fps) ? 1 : 0;
}

extern "C" EMSCRIPTEN_KEEPALIVE void x2me_key_event(int type, int code)
{
	x2me::host().queueExternalKey(type, code);
}

/* Virtual keypad: one call per press and release, no DOM keyboard events, so
 * a lost focus or a synthetic-event filter cannot swallow input. */
extern "C" EMSCRIPTEN_KEEPALIVE void x2me_web_key(int j2me_keycode, int is_down)
{
	x2me::host().queueExternalKey(is_down != 0 ? x2me::kKeyDown : x2me::kKeyUp,
	                              j2me_keycode);
}

extern "C" EMSCRIPTEN_KEEPALIVE void x2me_pointer_event(int type, int x, int y)
{
	x2me::host().queueExternalPointer(type, x, y);
}

extern "C" EMSCRIPTEN_KEEPALIVE int x2me_frame_count()
{
	return x2me::host().frameCount();
}

extern "C" EMSCRIPTEN_KEEPALIVE int x2me_set_screen_size(int width, int height)
{
	return x2me::host().resize(width, height) ? 1 : 0;
}

/* Returns (width << 16) | height from the JAD or jar manifest, or 0. */
extern "C" EMSCRIPTEN_KEEPALIVE int x2me_detect_screen(const char* jar, const char* jad)
{
	int width = 0;
	int height = 0;
	std::string source;
	if (!screenSizeFromJad(jad == nullptr ? "" : jad, width, height, source)
	    && !screenSizeFromJar(jar == nullptr ? "" : jar, width, height, source)) {
		return 0;
	}
	return (width << 16) | (height & 0xFFFF);
}

extern "C" EMSCRIPTEN_KEEPALIVE const unsigned char* x2me_framebuffer_ptr()
{
	return reinterpret_cast<const unsigned char*>(x2me::host().framebufferData());
}

extern "C" EMSCRIPTEN_KEEPALIVE int x2me_framebuffer_bytes()
{
	return static_cast<int>(x2me::host().framebufferBytes());
}

#endif

} // namespace

int main(int argc, char** argv)
{
	Options options;
	if (!parseArgs(argc, argv, options)) {
		printUsage();
		return 2;
	}
	if (options.version) {
		printVersion();
		return 0;
	}
	if (options.help) {
		printUsage();
		return 0;
	}

	resolveRuntimePaths(options);
	applyScreenSizeHint(options);

	if (!fileReadable(options.boot_jar)) {
		std::fprintf(stderr, "[X2ME] boot jar not found: %s\n", options.boot_jar.c_str());
		return 1;
	}
	if (!fileReadable(options.app_jar)) {
		std::fprintf(stderr, "[X2ME] app jar not found: %s\n", options.app_jar.c_str());
		return 1;
	}
	if (!options.suite_jar.empty() && !fileReadable(options.suite_jar)) {
		std::fprintf(stderr, "[X2ME] MIDlet jar not found: %s\n", options.suite_jar.c_str());
		return 1;
	}
	if (!options.jad.empty() && !fileReadable(options.jad)) {
		std::fprintf(stderr, "[X2ME] JAD not found: %s\n", options.jad.c_str());
		return 1;
	}

	if (options.frames > 0) {
		x2me::host().setMaxFrames(options.frames);
	}

	std::string title = "X2ME - J2ME Emulator";
	if (!options.suite_jar.empty()) {
		title = "X2ME - " + fileName(options.suite_jar);
	}
#ifdef __EMSCRIPTEN__
	const int web_size = x2meWebScreenHint();
	if (web_size != 0) {
		options.width = (web_size >> 16) & 0xFFFF;
		options.height = web_size & 0xFFFF;
	}
#endif
	if (!x2me::host().init(options.width, options.height, title)) {
		return 1;
	}
	if (options.frames > 0) {
		x2me::host().setMaxFrames(options.frames);
	}

#ifdef __EMSCRIPTEN__
	g_web_options = options;
	if (!bootWebJvm("", "", "", options.fps)) {
		x2me::host().shutdown();
		return 1;
	}
	std::printf("[X2ME] installing main loop\n");
	emscripten_set_main_loop_arg(webFrame, nullptr, 0, 1);
	return 0;
#endif

	std::string classpath = options.app_jar;
	if (!options.suite_jar.empty()) {
		classpath += PATHSEPARATOR;
		classpath += options.suite_jar;
	}

	std::printf("[X2ME] %s boot=%s classpath=%s\n", X2ME_VERSION,
	            options.boot_jar.c_str(), classpath.c_str());

	MiniJVM* jvm = jvm_create();
	if (jvm == nullptr) {
		std::fprintf(stderr, "[X2ME] jvm_create failed\n");
		x2me::host().shutdown();
		return 1;
	}
	jvm->startup_dir = utf8_create_c("./");
	jvm->max_heap_size = 128 * 1024 * 1024;
	jvm->max_vm_memory = 384 * 1024 * 1024;

	int exit_code = 0;
	if (jvm_init(jvm, const_cast<char*>(options.boot_jar.c_str()),
	             const_cast<char*>(classpath.c_str())) != 0) {
		std::fprintf(stderr, "[X2ME] jvm_init failed\n");
		exit_code = 1;
	} else {
		x2me_register_natives(jvm);

		std::string fps = std::to_string(options.fps);
		ArrayList* java_args = arraylist_create(0);
		arraylist_push_back(java_args, const_cast<char*>(options.suite_jar.c_str()));
		arraylist_push_back(java_args, const_cast<char*>(options.jad.c_str()));
		arraylist_push_back(java_args, const_cast<char*>(options.midlet.c_str()));
		arraylist_push_back(java_args, const_cast<char*>(fps.c_str()));

		s32 status = call_main(jvm, const_cast<char*>("x2me.Launcher"), java_args);
		if (status == RUNTIME_STATUS_EXCEPTION) {
			std::fprintf(stderr, "[X2ME] uncaught Java exception (see trace above)\n");
			exit_code = 1;
		} else if (status == RUNTIME_STATUS_ERROR) {
			std::fprintf(stderr, "[X2ME] runtime error while running x2me.Launcher\n");
			exit_code = 1;
		}
		arraylist_destroy(java_args);
	}

	std::printf("[X2ME] frames=%d framebuffer %dx%d hash=0x%016llx non-background=%u\n",
	            x2me::host().frameCount(), x2me::host().width(), x2me::host().height(),
	            static_cast<unsigned long long>(x2me::host().frameHash()),
	            x2me::host().nonBackgroundPixels());
	x2me::host().saveScreenshot(options.screenshot);
	x2me::host().shutdown();
	jvm_destroy(jvm);

	std::printf("[X2ME] exit %d\n", exit_code);
	return exit_code;
}
