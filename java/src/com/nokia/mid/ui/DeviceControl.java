/*
 * Nokia API for MicroEmulator
 * Copyright (C) 2003 Markus Heberling <markus@heberling.net>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * MODIFIED FOR X2ME: vibrate maps to the host, lights are no-ops.
 */

package com.nokia.mid.ui;

import x2me.port.Native;

public class DeviceControl {
        public static int getUserInactivityTime() {
                return 0;
        }

        public static void resetUserInactivityTime() {
        }

        public static void startVibra(int frequency, long duration) {
                if (frequency < 0 || frequency > 100) {
                        throw new IllegalArgumentException();
                }
                Native.vibrate(duration < 0 ? 0 : (int) duration);
        }

        public static void stopVibra() {
                Native.vibrate(0);
        }

        public static void setLights(int num, int level) {
                Native.log("[nokia] setLights(" + num + ", " + level + ")");
        }

        public static void flashLights(long duration) {
                Native.log("[nokia] flashLights(" + duration + ")");
        }
}
