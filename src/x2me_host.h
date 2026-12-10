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

enum KeyEventType {
	kKeyDown = 1,
	kKeyUp = 2,
	kKeyRepeat = 3,
};

enum PointerEventType {
	kPointerDown = 1,
	kPointerUp = 2,
	kPointerMove = 3,
};

struct PointerEvent {
	int type;
	int x;
	int y;
};

struct KeyEvent {
	int type;
	int code;
};

struct InjectedKey {
	int frame;
	int type;
	int code;
};

struct InjectedPointer {
	int frame;
	int type;
	int x;
	int y;
};

/**
 * SDL2 host: window, texture presentation, input queue and the last
 * presented ARGB frame. All rendering happens in the Java rasterizer; the
 * host only uploads the finished buffer, so a headless CI run
 * (SDL_VIDEODRIVER=dummy) exercises the same code path.
 */
class Host {
public:
	Host();
	~Host();

	bool init(int width, int height, const std::string& title);
	/** Resizes the framebuffer and texture; safe before or between boots. */
	bool resize(int width, int height);
	void shutdown();

	/** Pumps SDL events. Returns 1 when the app should exit. */
	int pump();
	void present(const int32_t* pixels, int width, int height);
	/**
	 * Uploads and shows the frame the last present() left behind. present()
	 * already does this on the render thread; the main loop calls it to publish
	 * frames produced by a Java Thread, which cannot touch the renderer.
	 */
	void flushPendingPresent();

	int width() const { return width_; }
	int height() const { return height_; }
	uint64_t ticks() const;
	int takeKey(KeyEvent& out);
	int takePointer(PointerEvent& out);
	void queueExternalKey(int type, int code) { queueKey(type, code); }
	void queueExternalPointer(int type, int x, int y) { queuePointer(type, x, y); }
	void requestQuit() { quit_ = true; }
	void resetQuit() { quit_ = false; }
	bool quitRequested() const { return quit_; }
	void setMaxFrames(int frames) { max_frames_ = frames; }
	void setTitle(const std::string& title);
	void addInjectedKey(int frame, int type, int code);
	void addInjectedPointer(int frame, int type, int x, int y);
	void vibrate(int ms);

	void saveScreenshot(const std::string& path) const;
	uint64_t frameHash() const;
	SDL_Window* window() const { return window_; }
	SDL_Renderer* renderer() const { return renderer_; }
	const uint32_t* framebufferData() const { return framebuffer_.data(); }
	size_t framebufferBytes() const { return framebuffer_.size() * sizeof(uint32_t); }
	uint32_t nonBackgroundPixels() const;
	int frameCount() const { return frame_count_; }

private:
	void drawTexture();
	void queueKey(int type, int code);
	void queuePointer(int type, int x, int y);
	void injectDueKeys();
	void injectDuePointers();

	SDL_Window* window_ = nullptr;
	SDL_Renderer* renderer_ = nullptr;
	SDL_Texture* texture_ = nullptr;
	std::vector<uint32_t> framebuffer_;
	std::deque<KeyEvent> keys_;
	std::deque<PointerEvent> pointers_;
	std::vector<InjectedKey> injected_;
	std::vector<InjectedPointer> injected_pointers_;
	size_t next_injected_ = 0;
	size_t next_injected_pointer_ = 0;
	int width_ = 0;
	int height_ = 0;
	bool quit_ = false;
	int frame_count_ = 0;
	/* Host iterations; drives --frames and --inject so event-driven
	 * games that paint rarely still terminate and receive keys. */
	int tick_count_ = 0;
	int present_failures_ = 0;
	int max_frames_ = 0;
	/* Set by present(); cleared by the blit. A frame produced on a worker
	 * thread stays dirty until the main loop publishes it. */
	bool frame_dirty_ = false;
};

Host& host();

} // namespace x2me
