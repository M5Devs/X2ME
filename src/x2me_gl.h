/*
 * X2ME - portable OpenGL ES 2.0 / WebGL scene backend.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

#pragma once

#include <cstdint>

namespace x2me {

/** True when this build contains the native GLES2 backend. */
bool gles_available();

/**
 * Renders a shader smoke triangle into an offscreen RGBA target and returns
 * the result as ARGB pixels. Returns 0 when no GLES2 context can be created.
 */
int gles_smoke_test(int32_t* pixels, int width, int height);

} // namespace x2me
