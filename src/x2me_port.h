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

#include "minijvm.h"

/** Registers x2me/port/Native methods with the VM. Call after jvm_init(). */
void x2me_register_natives(MiniJVM* jvm);
