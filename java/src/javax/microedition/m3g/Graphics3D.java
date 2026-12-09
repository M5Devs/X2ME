/*
 * X2ME - portable M3G subset.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package javax.microedition.m3g;

import java.util.Hashtable;
import java.util.Vector;

import javax.microedition.lcdui.Graphics;

/**
 * Graphics3D with a portable triangle renderer. The software renderer is used
 * when no OpenGL context is available; the native OpenGL ES 2.0 backend uses
 * the same scene traversal and shader-friendly vertex data.
 */
public class Graphics3D {
        public static final int ANTIALIAS = 2;
        public static final int DITHER = 4;
        public static final int TRUE_COLOR = 8;
        public static final int OVERWRITE = 16;

        private static Graphics3D instance;

        private Graphics targetGraphics;
        private Image2D targetImage;
        private Renderer renderer;
        private Object target;
        private Camera camera;
        private Transform cameraTransform;
        private final Vector lights = new Vector();
        private boolean depthEnabled = true;
        private int hints;
        private int viewportX;
        private int viewportY;
        private int viewportWidth;
        private int viewportHeight;
        private float depthNear = 0f;
        private float depthFar = 1f;

        public static final Graphics3D getInstance() {
                if (instance == null) {
                        instance = new Graphics3D();
                }
                return instance;
        }

        public static void initGraphics3D() {
                instance = null;
        }

        private Graphics3D() {
        }

        public void bindTarget(Object value) {
                bindTarget(value, true, 0);
        }

        public void bindTarget(Object value, boolean depth, int flags) {
                if (target != null) {
                        throw new IllegalStateException("target already bound");
                }
                if (value == null) {
                        throw new NullPointerException();
                }
                if (value instanceof Graphics) {
                        targetGraphics = (Graphics) value;
                        renderer = new Renderer(targetGraphics.getSurfaceWidth(),
                                        targetGraphics.getSurfaceHeight());
                        viewportWidth = renderer.width;
                        viewportHeight = renderer.height;
                } else if (value instanceof Image2D) {
                        targetImage = (Image2D) value;
                        renderer = new Renderer(targetImage.getWidth(), targetImage.getHeight());
                        viewportWidth = renderer.width;
                        viewportHeight = renderer.height;
                } else {
                        throw new IllegalArgumentException("target must be Graphics or Image2D");
                }
                target = value;
                depthEnabled = depth;
                hints = flags;
                viewportX = 0;
                viewportY = 0;
                renderer.setViewport(0, 0, viewportWidth, viewportHeight);
                renderer.setCamera(camera, cameraTransform);
                for (int i = 0; i < lights.size(); i++) {
                        Object[] entry = (Object[]) lights.elementAt(i);
                        if (entry != null) {
                                renderer.addLight((Light) entry[0], (Transform) entry[1]);
                        }
                }
        }

        public void releaseTarget() {
                if (target == null) {
                        return;
                }
                if (targetGraphics != null) {
                        targetGraphics.drawRGB(renderer.color, 0, renderer.width, 0, 0,
                                        renderer.width, renderer.height, true);
                } else if (targetImage != null) {
                        int[] dst = targetImage.getPixels();
                        System.arraycopy(renderer.color, 0, dst, 0,
                                        Math.min(dst.length, renderer.color.length));
                }
                target = null;
                targetGraphics = null;
                targetImage = null;
                renderer = null;
        }

        public void setViewport(int x, int y, int width, int height) {
                if (width <= 0 || height <= 0
                                || width > Defs.MAX_VIEWPORT_DIMENSION
                                || height > Defs.MAX_VIEWPORT_DIMENSION) {
                        throw new IllegalArgumentException();
                }
                viewportX = x;
                viewportY = y;
                viewportWidth = width;
                viewportHeight = height;
                if (renderer != null) {
                        renderer.setViewport(x, y, width, height);
                }
        }

        public void clear(Background background) {
                checkTarget();
                renderer.clear(background);
        }

        public void render(World world) {
                checkTarget();
                if (camera == null && world != null && world.getActiveCamera() != null) {
                        Camera active = world.getActiveCamera();
                        renderer.setCamera(active, new Transform(active.transform));
                }
                renderer.renderWorld(world);
        }

        public void render(VertexBuffer vertices, IndexBuffer primitives,
                           Appearance appearance, Transform transform) {
                render(vertices, primitives, appearance, transform, -1);
        }

        public void render(VertexBuffer vertices, IndexBuffer primitives,
                           Appearance appearance, Transform transform, int scope) {
                checkTarget();
                float[] model = transform == null ? identity() : transform.copyMatrix();
                renderer.renderMesh(vertices, primitives, appearance, model);
        }

        public void render(Node node, Transform transform) {
                checkTarget();
                if (node == null) {
                        return;
                }
                float[] model = transform == null ? identity() : transform.copyMatrix();
                renderer.renderNode(node, model);
        }

        public void setCamera(Camera camera, Transform transform) {
                this.camera = camera;
                this.cameraTransform = transform == null ? null : new Transform(transform);
                if (renderer != null) {
                        renderer.setCamera(camera, cameraTransform);
                }
        }

        public int addLight(Light light, Transform transform) {
                if (light == null) {
                        throw new NullPointerException();
                }
                int index = lights.size();
                lights.addElement(new Object[]{light,
                                transform == null ? new Transform() : new Transform(transform)});
                if (renderer != null) {
                        renderer.addLight(light, transform);
                }
                return index;
        }

        public void setLight(int index, Light light, Transform transform) {
                if (index < 0) {
                        throw new IndexOutOfBoundsException();
                }
                while (lights.size() <= index) {
                        lights.addElement(null);
                }
                lights.setElementAt(light == null ? null
                                : new Object[]{light,
                                                transform == null ? new Transform() : new Transform(transform)},
                                index);
                if (renderer != null) {
                        renderer.setLight(index, light, transform);
                }
        }

        public void resetLights() {
                lights.removeAllElements();
                if (renderer != null) {
                        renderer.resetLights();
                }
        }

        public static Hashtable getProperties() {
                Hashtable props = new Hashtable();
                props.put("supportAntialiasing", Boolean.FALSE);
                props.put("supportTrueColor", Boolean.TRUE);
                props.put("supportDithering", Boolean.TRUE);
                props.put("supportMipmapping", Boolean.FALSE);
                props.put("supportPerspectiveCorrection", Boolean.TRUE);
                props.put("supportLocalCameraLighting", Boolean.FALSE);
                props.put("maxLights", new Integer(Defs.MAX_LIGHTS));
                props.put("maxViewportWidth", new Integer(Defs.MAX_VIEWPORT_WIDTH));
                props.put("maxViewportHeight", new Integer(Defs.MAX_VIEWPORT_HEIGHT));
                props.put("maxViewportDimension", new Integer(Defs.MAX_VIEWPORT_DIMENSION));
                props.put("maxTextureDimension", new Integer(Defs.MAX_TEXTURE_DIMENSION));
                props.put("maxSpriteCropDimension", new Integer(Defs.MAX_TEXTURE_DIMENSION));
                props.put("numTextureUnits", new Integer(Defs.NUM_TEXTURE_UNITS));
                props.put("maxTransformsPerVertex", new Integer(1));
                props.put("renderer", "x2me-portable");
                return props;
        }

        public void setDepthRange(float near, float far) {
                depthNear = near;
                depthFar = far;
        }

        public Camera getCamera(Transform transform) {
                if (transform != null) {
                        if (cameraTransform == null) {
                                transform.setIdentity();
                        } else {
                                transform.set(cameraTransform);
                        }
                }
                return camera;
        }

        public float getDepthRangeFar() {
                return depthFar;
        }

        public float getDepthRangeNear() {
                return depthNear;
        }

        public Light getLight(int index, Transform transform) {
                Object[] entry = (Object[]) lights.elementAt(index);
                if (entry == null) {
                        return null;
                }
                if (transform != null) {
                        transform.set((Transform) entry[1]);
                }
                return (Light) entry[0];
        }

        public int getLightCount() {
                return lights.size();
        }

        public Object getTarget() {
                return target;
        }

        public int getViewportHeight() {
                return viewportHeight;
        }

        public int getViewportWidth() {
                return viewportWidth;
        }

        public int getViewportX() {
                return viewportX;
        }

        public int getViewportY() {
                return viewportY;
        }

        public int getHints() {
                return hints;
        }

        public boolean isDepthBufferEnabled() {
                return depthEnabled;
        }

        private void checkTarget() {
                if (target == null) {
                        throw new IllegalStateException("no Graphics3D target bound");
                }
        }

        private static float[] identity() {
                float[] m = new float[16];
                m[0] = m[5] = m[10] = m[15] = 1f;
                return m;
        }
}
