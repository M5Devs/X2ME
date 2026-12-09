/*
 * X2ME - portable Mascot Capsule support.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package ru.woesss.j2me.micro3d;

public final class MathUtil {
        public static final float TO_FLOAT = 1f / 4096f;
        private static final float DEG_TO_RAD = 0.017453292519943295f;

        private MathUtil() {
        }

        public static int iSin(int angle) {
                return (int) Math.round(Math.sin(angle * DEG_TO_RAD) * 4096.0);
        }

        public static int iCos(int angle) {
                return (int) Math.round(Math.cos(angle * DEG_TO_RAD) * 4096.0);
        }

        public static int uSqrt(int value) {
                if (value <= 0) {
                        return 0;
                }
                long v = value;
                long x = v;
                long y = (x + 1) / 2;
                while (y < x) {
                        x = y;
                        y = (x + v / x) / 2;
                }
                return (int) x;
        }

        public static float clamp(float value, float min, float max) {
                return value < min ? min : value > max ? max : value;
        }
}
