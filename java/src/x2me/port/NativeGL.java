/*
 * X2ME - cross-platform J2ME emulator
 *
 * Portable OpenGL ES 2.0 / WebGL-compatible scene backend. The software
 * rasterizer remains the guaranteed fallback; this facade is used by hosts
 * that expose the optional native GLES2 context.
 */
package x2me.port;

public final class NativeGL {
        private NativeGL() {
        }

        /** True when the native GLES2 backend was compiled into this host. */
        public static native boolean available();

        /**
         * Renders the GLES2 shader smoke triangle into an offscreen target.
         *
         * @return 1 on success, 0 when no GLES2 context is available.
         */
        public static native int smokeTest(int[] pixels, int width, int height);
}
