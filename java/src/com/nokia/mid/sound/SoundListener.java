/*
 * Copyright 2017 Nikita Shakarun
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * MODIFIED FOR X2ME: portable mixer/MMAPI backend, no Android dependencies.
 */

package com.nokia.mid.sound;

public interface SoundListener {
        void soundStateChanged(Sound sound, int event);
}
