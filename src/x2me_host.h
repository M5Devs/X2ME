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

#include <cstdint>
#include <deque>
#include <string>
#include <vector>

struct SDL_Window;
struct SDL_Renderer;
struct SDL_Texture;

namespace x2me {

/**
 * SDL2 host: owns the window, the ARGB framebuffer and the input queue.
 * The framebuffer is always maintained in system memory so the emulator can
 * run headless (SDL_VIDEODRIVER=dummy) and dump frames in CI.
 */
class Host {
public:
	Host();
	~Host();

	bool init(int width, int height, const std::string& title);
	void shutdown();

	/** Pumps SDL events. Returns 1 when the app should exit. */
	int pump();
	void present();

	void fillRect(int x, int y, int w, int h, uint32_t argb);
	void drawLine(int x1, int y1, int x2, int y2, uint32_t argb);
	void drawRGB(const int32_t* src, int offset, int scanlength,
	             int x, int y, int w, int h, bool processAlpha);

	int width() const { return width_; }
	int height() const { return height_; }
	uint64_t ticks() const;
	int takeKey();
	void requestQuit() { quit_ = true; }
	void setMaxFrames(int frames) { max_frames_ = frames; }

	void saveScreenshot(const std::string& path) const;
	uint64_t frameHash() const;
	uint32_t nonBackgroundPixels() const;

private:
	void blitPixel(int x, int y, uint32_t argb);

	SDL_Window* window_ = nullptr;
	SDL_Renderer* renderer_ = nullptr;
	SDL_Texture* texture_ = nullptr;
	std::vector<uint32_t> framebuffer_;
	std::deque<int> keys_;
	int width_ = 0;
	int height_ = 0;
	bool quit_ = false;
	int frame_count_ = 0;
	int max_frames_ = 0;
};

Host& host();

} // namespace x2me
