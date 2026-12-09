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

// miniJVM's headers are C headers, but d_type.h includes mimalloc.h from
// inside an extern "C" block. mimalloc.h has C++ templates, so it must be
// parsed first at global scope; its include guard then keeps the nested
// include a no-op.
#include "mimalloc.h"

extern "C" {
#include "jvm.h"
#include "jvm_util.h"
}
