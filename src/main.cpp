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

struct Options {
	std::string boot_jar = X2ME_DEFAULT_BOOT_JAR;
	std::string app_jar = X2ME_DEFAULT_APP_JAR;
	std::string suite_jar;
	std::string jad;
	std::string midlet;
	std::string screenshot;
	int width = 240;
	int height = 320;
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
			"  --frames <n>        exit after n frames (headless CI)\n"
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
		} else if (arg == "--height") {
			const char* value = next("--height");
			if (value == nullptr) return false;
			options.height = std::atoi(value);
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
		/* Emscripten has no GC thread; jvm_destroy would wait forever. The
		   old VM is intentionally abandoned and released by the page unload. */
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
	if (g_web_jvm == nullptr) {
		return;
	}
	s32 status = call_method(g_web_jvm, const_cast<char*>("x2me.Launcher"),
	                         const_cast<char*>("frame"), const_cast<char*>("()V"), nullptr);
	if (status == RUNTIME_STATUS_EXCEPTION || status == RUNTIME_STATUS_ERROR) {
		std::fprintf(stderr, "[X2ME] frame failed (status %d)\n", status);
		x2me::host().requestQuit();
	}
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

extern "C" EMSCRIPTEN_KEEPALIVE void x2me_pointer_event(int type, int x, int y)
{
	x2me::host().queueExternalPointer(type, x, y);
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
