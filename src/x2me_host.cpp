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

#include <SDL.h>

#include <cstdio>
#include <cstdlib>
#include <cstring>

namespace x2me {
namespace {

constexpr int kBackground = 0xFF202020;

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
	case SDLK_F1: return -6;      // Canvas.KEY_SOFT_LEFT
	case SDLK_F2: return -7;      // Canvas.KEY_SOFT_RIGHT
	default: break;
	}
	if (sym >= SDLK_0 && sym <= SDLK_9) {
		return static_cast<int>(sym); // ASCII '0'..'9'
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

	if (SDL_Init(SDL_INIT_VIDEO | SDL_INIT_EVENTS | SDL_INIT_TIMER) != 0) {
		std::fprintf(stderr, "[X2ME] SDL_Init failed: %s\n", SDL_GetError());
		return false;
	}

	window_ = SDL_CreateWindow(title.c_str(), SDL_WINDOWPOS_CENTERED, SDL_WINDOWPOS_CENTERED,
	                           width * 2, height * 2, SDL_WINDOW_SHOWN | SDL_WINDOW_RESIZABLE);
	if (window_ == nullptr) {
		std::fprintf(stderr, "[X2ME] SDL_CreateWindow failed: %s\n", SDL_GetError());
		return false;
	}

	// SDL_Renderer maps to OpenGL on desktop and WebGL (GLES2) under Emscripten.
	// Headless CI (dummy video driver) has no renderer; the framebuffer still works.
	renderer_ = SDL_CreateRenderer(window_, -1,
	                               SDL_RENDERER_ACCELERATED | SDL_RENDERER_PRESENTVSYNC);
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
		std::fprintf(stderr, "[X2ME] no SDL renderer (%s); running headless framebuffer only\n",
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

void Host::shutdown()
{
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
			if (code != 0) {
				keys_.push_back(code);
			}
			break;
		}
		default:
			break;
		}
	}
	if (max_frames_ > 0 && frame_count_ >= max_frames_) {
		quit_ = true;
	}
	return quit_ ? 1 : 0;
}

void Host::present()
{
	if (renderer_ != nullptr && texture_ != nullptr) {
		SDL_UpdateTexture(texture_, nullptr, framebuffer_.data(), width_ * 4);
		SDL_RenderClear(renderer_);
		SDL_RenderCopy(renderer_, texture_, nullptr, nullptr);
		SDL_RenderPresent(renderer_);
	}
	frame_count_++;
}

void Host::fillRect(int x, int y, int w, int h, uint32_t argb)
{
	int x0 = x < 0 ? 0 : x;
	int y0 = y < 0 ? 0 : y;
	int x1 = x + w > width_ ? width_ : x + w;
	int y1 = y + h > height_ ? height_ : y + h;
	for (int py = y0; py < y1; py++) {
		uint32_t* row = framebuffer_.data() + static_cast<size_t>(py) * width_;
		for (int px = x0; px < x1; px++) {
			row[px] = argb;
		}
	}
}

void Host::blitPixel(int x, int y, uint32_t argb)
{
	if (x < 0 || y < 0 || x >= width_ || y >= height_) {
		return;
	}
	framebuffer_[static_cast<size_t>(y) * width_ + x] = argb;
}

void Host::drawLine(int x1, int y1, int x2, int y2, uint32_t argb)
{
	int dx = std::abs(x2 - x1);
	int dy = std::abs(y2 - y1);
	int sx = x1 < x2 ? 1 : -1;
	int sy = y1 < y2 ? 1 : -1;
	int err = dx - dy;
	for (;;) {
		blitPixel(x1, y1, argb);
		if (x1 == x2 && y1 == y2) {
			break;
		}
		int e2 = err * 2;
		if (e2 > -dy) {
			err -= dy;
			x1 += sx;
		}
		if (e2 < dx) {
			err += dx;
			y1 += sy;
		}
	}
}

void Host::drawRGB(const int32_t* src, int offset, int scanlength,
                   int x, int y, int w, int h, bool processAlpha)
{
	for (int row = 0; row < h; row++) {
		int py = y + row;
		if (py < 0 || py >= height_) {
			continue;
		}
		uint32_t* dst = framebuffer_.data() + static_cast<size_t>(py) * width_;
		const int32_t* line = src + offset + static_cast<size_t>(row) * scanlength;
		for (int col = 0; col < w; col++) {
			int px = x + col;
			if (px < 0 || px >= width_) {
				continue;
			}
			uint32_t color = static_cast<uint32_t>(line[col]);
			if (processAlpha) {
				uint32_t alpha = color >> 24;
				if (alpha == 0) {
					continue;
				}
				if (alpha != 0xFF) {
					uint32_t d = dst[px];
					uint32_t inv = 255 - alpha;
					uint32_t r = ((((color >> 16) & 0xFF) * alpha) + (((d >> 16) & 0xFF) * inv)) / 255;
					uint32_t g = ((((color >> 8) & 0xFF) * alpha) + (((d >> 8) & 0xFF) * inv)) / 255;
					uint32_t b = (((color & 0xFF) * alpha) + ((d & 0xFF) * inv)) / 255;
					color = 0xFF000000u | (r << 16) | (g << 8) | b;
				}
			} else {
				color |= 0xFF000000u;
			}
			dst[px] = color;
		}
	}
}

uint64_t Host::ticks() const
{
	return SDL_GetTicks64();
}

int Host::takeKey()
{
	if (keys_.empty()) {
		return 0;
	}
	int key = keys_.front();
	keys_.pop_front();
	return key;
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
		if ((pixel & 0x00FFFFFFu) != (static_cast<uint32_t>(kBackground) & 0x00FFFFFFu)) {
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
