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
#include "x2me_audio.h"

#include <SDL.h>

#ifdef __EMSCRIPTEN__
#include <emscripten/threading.h>
#endif

#include <algorithm>
#include <cstdio>
#include <cstdlib>
#include <cstring>

namespace x2me {
namespace {

constexpr uint32_t kBackground = 0xFF000000;

void windowToFramebuffer(SDL_Renderer* renderer, int windowX, int windowY,
                        int framebufferWidth, int framebufferHeight, int& x, int& y)
{
        float logicalX = static_cast<float>(windowX);
        float logicalY = static_cast<float>(windowY);
        if (renderer != nullptr) {
                SDL_RenderWindowToLogical(renderer, windowX, windowY, &logicalX, &logicalY);
        }
        x = static_cast<int>(logicalX);
        y = static_cast<int>(logicalY);
        if (x < 0) x = 0;
        if (y < 0) y = 0;
        if (x >= framebufferWidth) x = framebufferWidth - 1;
        if (y >= framebufferHeight) y = framebufferHeight - 1;
}

int keyToJ2me(SDL_Keycode sym)
{
	switch (sym) {
	case SDLK_UP: return -1;      // Canvas.KEY_UP
	case SDLK_DOWN: return -2;    // Canvas.KEY_DOWN
	case SDLK_LEFT: return -3;    // Canvas.KEY_LEFT
	case SDLK_RIGHT: return -4;   // Canvas.KEY_RIGHT
	case SDLK_SPACE:
	case SDLK_RETURN:
	case SDLK_KP_ENTER: return -5; // Canvas.KEY_FIRE
	case SDLK_BACKSPACE: return -8; // Canvas.KEY_CLEAR
	case SDLK_F1:
	case SDLK_z: return -6;       // Canvas.KEY_SOFT_LEFT
	case SDLK_F2:
	case SDLK_x: return -7;       // Canvas.KEY_SOFT_RIGHT
	case SDLK_ASTERISK:
	case SDLK_KP_MULTIPLY: return 42; // Canvas.KEY_STAR
	case SDLK_HASH:
	case SDLK_KP_DIVIDE: return 35;   // Canvas.KEY_POUND
	default: break;
	}
	if (sym >= SDLK_0 && sym <= SDLK_9) {
		return static_cast<int>(sym); // ASCII '0'..'9'
	}
	if (sym >= SDLK_KP_0 && sym <= SDLK_KP_9) {
		return '0' + static_cast<int>(sym - SDLK_KP_0);
	}
	if (sym >= SDLK_a && sym <= SDLK_z) {
		return static_cast<int>(sym);
	}
	switch (sym) {
	case SDLK_COMMA: return ',';
	case SDLK_PERIOD: return '.';
	case SDLK_MINUS: return '-';
	case SDLK_EQUALS: return '=';
	case SDLK_SEMICOLON: return ';';
	case SDLK_SLASH: return '/';
	case SDLK_LEFTBRACKET: return '[';
	case SDLK_RIGHTBRACKET: return ']';
	default: break;
	}
	return 0;
}

} // namespace

Host::Host() = default;

Host::~Host()
{
	shutdown();
}

bool Host::init(int width, int height, const std::string& title)
{
	width_ = width;
	height_ = height;
	framebuffer_.assign(static_cast<size_t>(width) * height, kBackground);

	if (SDL_Init(SDL_INIT_VIDEO | SDL_INIT_AUDIO | SDL_INIT_EVENTS | SDL_INIT_TIMER) != 0) {
		std::fprintf(stderr, "[X2ME] SDL_Init failed: %s\n", SDL_GetError());
		return false;
	}
	audio().init();

	window_ = SDL_CreateWindow(title.c_str(), SDL_WINDOWPOS_CENTERED, SDL_WINDOWPOS_CENTERED,
	                           width * 2, height * 2, SDL_WINDOW_SHOWN | SDL_WINDOW_RESIZABLE);
	if (window_ == nullptr) {
		std::fprintf(stderr, "[X2ME] SDL_CreateWindow failed: %s\n", SDL_GetError());
		return false;
	}

	// Pacing is owned by the Java frame loop, so no PRESENTVSYNC here.
	renderer_ = SDL_CreateRenderer(window_, -1, SDL_RENDERER_ACCELERATED);
	if (renderer_ == nullptr) {
		renderer_ = SDL_CreateRenderer(window_, -1, SDL_RENDERER_SOFTWARE);
	}
	if (renderer_ != nullptr) {
		SDL_SetHint(SDL_HINT_RENDER_SCALE_QUALITY, "0");
		SDL_RenderSetLogicalSize(renderer_, width, height);
		texture_ = SDL_CreateTexture(renderer_, SDL_PIXELFORMAT_ARGB8888,
		                             SDL_TEXTUREACCESS_STREAMING, width, height);
		if (texture_ == nullptr) {
			std::fprintf(stderr, "[X2ME] SDL_CreateTexture failed: %s\n", SDL_GetError());
		}
	} else {
		std::fprintf(stderr, "[X2ME] no SDL renderer (%s); headless framebuffer only\n",
		             SDL_GetError());
	}

	if (const char* frames = std::getenv("X2ME_MAX_FRAMES")) {
		max_frames_ = std::atoi(frames);
	}

	const char* video = SDL_GetCurrentVideoDriver();
	std::printf("[X2ME] host %dx%d video=%s renderer=%s\n", width, height,
	            video ? video : "none", renderer_ ? "yes" : "none");
	return true;
}

bool Host::resize(int width, int height)
{
        if (width < 32 || height < 32 || width > 4096 || height > 4096) {
                return false;
        }
        if (width == width_ && height == height_ && !framebuffer_.empty()) {
                return true;
        }
        width_ = width;
        height_ = height;
        framebuffer_.assign(static_cast<size_t>(width) * height, kBackground);
        if (window_ != nullptr) {
                SDL_SetWindowSize(window_, width * 2, height * 2);
        }
        if (renderer_ != nullptr) {
                if (texture_ != nullptr) {
                        SDL_DestroyTexture(texture_);
                }
                SDL_RenderSetLogicalSize(renderer_, width, height);
                texture_ = SDL_CreateTexture(renderer_, SDL_PIXELFORMAT_ARGB8888,
                                             SDL_TEXTUREACCESS_STREAMING, width, height);
                if (texture_ != nullptr) {
                        /* Resizing the window clears the canvas; blit the frame we
                         * still hold so it never shows an empty screen. */
                        SDL_UpdateTexture(texture_, nullptr, framebuffer_.data(), width_ * 4);
                        drawTexture();
                }
        }
        std::printf("[X2ME] screen %dx%d\n", width_, height_);
        return true;
}

void Host::shutdown()
{
	audio().shutdown();
	if (texture_ != nullptr) {
		SDL_DestroyTexture(texture_);
		texture_ = nullptr;
	}
	if (renderer_ != nullptr) {
		SDL_DestroyRenderer(renderer_);
		renderer_ = nullptr;
	}
	if (window_ != nullptr) {
		SDL_DestroyWindow(window_);
		window_ = nullptr;
	}
	SDL_Quit();
}

void Host::queueKey(int type, int code)
{
	if (code != 0) {
		keys_.push_back({type, code});
	}
}

void Host::queuePointer(int type, int x, int y)
{
	pointers_.push_back({type, x, y});
}

void Host::injectDueKeys()
{
	while (next_injected_ < injected_.size()) {
		const InjectedKey& key = injected_[next_injected_];
		if (key.frame > tick_count_) {
			break;
		}
		queueKey(key.type, key.code);
		next_injected_++;
	}
}

void Host::injectDuePointers()
{
	while (next_injected_pointer_ < injected_pointers_.size()) {
		const InjectedPointer& pointer = injected_pointers_[next_injected_pointer_];
		if (pointer.frame > tick_count_) {
			break;
		}
		queuePointer(pointer.type, pointer.x, pointer.y);
		next_injected_pointer_++;
	}
}

int Host::pump()
{
	SDL_Event event;
	while (SDL_PollEvent(&event) != 0) {
		switch (event.type) {
		case SDL_QUIT:
			quit_ = true;
			break;
		case SDL_KEYDOWN: {
			if (event.key.keysym.sym == SDLK_ESCAPE) {
				quit_ = true;
				break;
			}
			int code = keyToJ2me(event.key.keysym.sym);
			queueKey(event.key.repeat ? kKeyRepeat : kKeyDown, code);
			break;
		}
		case SDL_KEYUP: {
			int code = keyToJ2me(event.key.keysym.sym);
			queueKey(kKeyUp, code);
			break;
		}
		case SDL_MOUSEBUTTONDOWN: {
			int x = 0;
			int y = 0;
			windowToFramebuffer(renderer_, event.button.x, event.button.y,
			                    width_, height_, x, y);
			queuePointer(kPointerDown, x, y);
			break;
		}
		case SDL_MOUSEBUTTONUP: {
			int x = 0;
			int y = 0;
			windowToFramebuffer(renderer_, event.button.x, event.button.y,
			                    width_, height_, x, y);
			queuePointer(kPointerUp, x, y);
			break;
		}
		case SDL_MOUSEMOTION:
			if ((event.motion.state & SDL_BUTTON_LMASK) != 0) {
				int x = 0;
				int y = 0;
				windowToFramebuffer(renderer_, event.motion.x, event.motion.y,
				                    width_, height_, x, y);
				queuePointer(kPointerMove, x, y);
			}
			break;
		case SDL_FINGERDOWN:
			queuePointer(kPointerDown,
			             static_cast<int>(event.tfinger.x * width_),
			             static_cast<int>(event.tfinger.y * height_));
			break;
		case SDL_FINGERUP:
			queuePointer(kPointerUp,
			             static_cast<int>(event.tfinger.x * width_),
			             static_cast<int>(event.tfinger.y * height_));
			break;
		case SDL_FINGERMOTION:
			queuePointer(kPointerMove,
			             static_cast<int>(event.tfinger.x * width_),
			             static_cast<int>(event.tfinger.y * height_));
			break;
		default:
			break;
		}
	}

	injectDueKeys();
	injectDuePointers();
	tick_count_++;

	if (max_frames_ > 0 && tick_count_ >= max_frames_) {
		quit_ = true;
	}
	return quit_ ? 1 : 0;
}

void Host::present(const int32_t* pixels, int width, int height)
{
	if (pixels == nullptr || width != width_ || height != height_) {
		std::fprintf(stderr, "[X2ME] present size mismatch: %dx%d vs %dx%d\n",
		             width, height, width_, height_);
		return;
	}
	/* Java draws into x2me.port.Screen's array; this is the present buffer.
	 * Copying it in one shot means a half-painted frame is never visible. */
	std::memcpy(framebuffer_.data(), pixels, static_cast<size_t>(width) * height * 4);
	frame_dirty_ = true;
#ifdef __EMSCRIPTEN__
	if (frame_count_ == 0) {
		std::printf("[X2ME] first frame presented\n");
	}
	frame_count_++;
	/* WebGL lives only on the browser's main thread. A game that repaints from
	 * a Java Thread (1942 runs its whole loop in one) must not reach the
	 * renderer from a worker, where glBindTexture has no context. */
	if (!emscripten_is_main_runtime_thread()) {
		return;
	}
#else
	frame_count_++;
#endif
	flushPendingPresent();
}

void Host::flushPendingPresent()
{
	if (!frame_dirty_) {
		return;
	}
	frame_dirty_ = false;
	if (renderer_ == nullptr || texture_ == nullptr) {
		return;
	}
	if (SDL_UpdateTexture(texture_, nullptr, framebuffer_.data(), width_ * 4) != 0) {
		if (present_failures_++ == 0) {
			std::fprintf(stderr, "[X2ME] present failed: %s\n", SDL_GetError());
		}
		return;
	}
	drawTexture();
}

void Host::drawTexture()
{
	/* No SDL_RenderClear: the streaming texture covers the whole target, so a
	 * clear only opens a window in which the browser can composite an empty
	 * (black) canvas.  Nothing else draws here, so the texture is the frame. */
	if (SDL_RenderCopy(renderer_, texture_, nullptr, nullptr) != 0) {
		if (present_failures_++ == 0) {
			std::fprintf(stderr, "[X2ME] blit failed: %s\n", SDL_GetError());
		}
		return;
	}
	SDL_RenderPresent(renderer_);
}

uint64_t Host::ticks() const
{
	return SDL_GetTicks64();
}

int Host::takeKey(KeyEvent& out)
{
	if (keys_.empty()) {
		return 0;
	}
	out = keys_.front();
	keys_.pop_front();
	return 1;
}

int Host::takePointer(PointerEvent& out)
{
	if (pointers_.empty()) {
		return 0;
	}
	out = pointers_.front();
	pointers_.pop_front();
	return 1;
}

void Host::setTitle(const std::string& title)
{
	if (window_ != nullptr) {
		SDL_SetWindowTitle(window_, title.c_str());
	}
}

void Host::addInjectedKey(int frame, int type, int code)
{
	injected_.push_back({frame, type, code});
	std::stable_sort(injected_.begin(), injected_.end(),
	                 [](const InjectedKey& a, const InjectedKey& b) {
		                 return a.frame < b.frame;
	                 });
}

void Host::addInjectedPointer(int frame, int type, int x, int y)
{
	injected_pointers_.push_back({frame, type, x, y});
	std::stable_sort(injected_pointers_.begin(), injected_pointers_.end(),
	                 [](const InjectedPointer& a, const InjectedPointer& b) {
		                 return a.frame < b.frame;
	                 });
}

void Host::vibrate(int ms)
{
	std::printf("[X2ME] vibrate(%d ms) requested (no-op on desktop)\n", ms);
}

void Host::saveScreenshot(const std::string& path) const
{
	if (path.empty()) {
		return;
	}
	SDL_Surface* surface = SDL_CreateRGBSurfaceFrom(const_cast<uint32_t*>(framebuffer_.data()),
	                                                width_, height_, 32, width_ * 4,
	                                                0x00FF0000, 0x0000FF00, 0x000000FF, 0xFF000000);
	if (surface == nullptr) {
		std::fprintf(stderr, "[X2ME] screenshot surface failed: %s\n", SDL_GetError());
		return;
	}
	if (SDL_SaveBMP(surface, path.c_str()) == 0) {
		std::printf("[X2ME] screenshot written: %s\n", path.c_str());
	} else {
		std::fprintf(stderr, "[X2ME] SDL_SaveBMP failed: %s\n", SDL_GetError());
	}
	SDL_FreeSurface(surface);
}

uint64_t Host::frameHash() const
{
	uint64_t hash = 1469598103934665603ull;
	for (uint32_t pixel : framebuffer_) {
		hash ^= pixel;
		hash *= 1099511628211ull;
	}
	return hash;
}

uint32_t Host::nonBackgroundPixels() const
{
	uint32_t count = 0;
	for (uint32_t pixel : framebuffer_) {
		if ((pixel & 0x00FFFFFFu) != (kBackground & 0x00FFFFFFu)) {
			count++;
		}
	}
	return count;
}

Host& host()
{
	static Host instance;
	return instance;
}

} // namespace x2me
