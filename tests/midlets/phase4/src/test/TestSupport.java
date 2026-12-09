package test;

import x2me.port.Native;

public final class TestSupport {
        private TestSupport() {
        }

        public static void log(String message) {
                Native.log("[TEST] " + message);
        }
}
