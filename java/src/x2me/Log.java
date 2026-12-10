package x2me;

import x2me.port.Native;

/**
 * Throwable logging shared by the launcher and the LCDUI implementation.
 *
 * A game that throws on every frame would otherwise bury the console in
 * identical stack traces, so repeats of the same message are collapsed after
 * the first few and summarised periodically.
 */
public final class Log {

        private static final int FULL_TRACES = 3;
        private static final int SUMMARY_EVERY = 300;

        private static String lastMessage;
        private static int repeats;

        private Log() {
        }

        public static void throwable(String context, Throwable t) {
                String message = context + ": " + t;
                if (message.equals(lastMessage)) {
                        repeats++;
                        if (repeats > FULL_TRACES) {
                                if (repeats % SUMMARY_EVERY == 0) {
                                        Native.log("[x2me] " + message + " (repeated " + repeats + " times)");
                                }
                                return;
                        }
                } else {
                        lastMessage = message;
                        repeats = 1;
                }
                Native.log("[x2me] " + message);
                try {
                        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                        java.io.PrintStream stream = new java.io.PrintStream(bytes);
                        t.printStackTrace(stream);
                        stream.flush();
                        Native.log(bytes.toString());
                } catch (Throwable ignored) {
                }
        }
}
