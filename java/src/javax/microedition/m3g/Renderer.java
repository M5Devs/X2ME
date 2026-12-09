/*
 * X2ME - portable M3G rasterizer.
 * Copyright (C) 2026 The X2ME Contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * This is the portable fallback used when a native OpenGL ES 2.0 context is
 * unavailable (for example headless CI). It implements the same triangle
 * submission contract as x2me.port.NativeGL, so the scene graph and shader
 * path stay identical.
 */

package javax.microedition.m3g;

import java.util.Vector;


final class Renderer {
        final int width;
        final int height;
        final int[] color;
        final float[] depth;

        private int vpX;
        private int vpY;
        private int vpW;
        private int vpH;

        private float[] view = identity();
        private float[] projection = identity();
        private final Vector lights = new Vector();

        Renderer(int width, int height) {
                this.width = width;
                this.height = height;
                this.color = new int[width * height];
                this.depth = new float[width * height];
                setViewport(0, 0, width, height);
        }

        void setViewport(int x, int y, int width, int height) {
                vpX = x;
                vpY = y;
                vpW = width > 0 ? width : this.width;
                vpH = height > 0 ? height : this.height;
        }

        void setCamera(Camera camera, Transform transform) {
                if (camera == null) {
                        view = identity();
                        projection = identity();
                        return;
                }
                projection = camera.projection().copyMatrix();
                if (transform == null) {
                        view = identity();
                } else {
                        float[] inv = new float[16];
                        if (Transform.invert(transform.matrix, inv)) {
                                view = inv;
                        } else {
                                view = identity();
                        }
                }
        }

        void addLight(Light light, Transform transform) {
                if (light == null) {
                        return;
                }
                int index = lights.size();
                for (int i = 0; i < lights.size(); i++) {
                        Object[] entry = (Object[]) lights.elementAt(i);
                        if (entry[0] == light) {
                                index = i;
                                break;
                        }
                }
                Object[] entry = new Object[]{light, transform == null ? new Transform() : new Transform(transform)};
                if (index == lights.size()) {
                        lights.addElement(entry);
                } else {
                        lights.setElementAt(entry, index);
                }
        }

        void setLight(int index, Light light, Transform transform) {
                while (lights.size() <= index) {
                        lights.addElement(null);
                }
                lights.setElementAt(light == null ? null
                                : new Object[]{light, transform == null ? new Transform() : new Transform(transform)},
                                index);
        }

        void resetLights() {
                lights.removeAllElements();
        }

        int lightCount() {
                return lights.size();
        }

        void clear(Background background) {
                int argb = background == null ? 0xFF000000 : background.getColor();
                for (int i = 0; i < color.length; i++) {
                        color[i] = argb;
                        depth[i] = Float.POSITIVE_INFINITY;
                }
        }

        void renderWorld(World world) {
                if (world == null) {
                        return;
                }
                clear(world.getBackground());
                for (int i = 0; i < world.getChildCount(); i++) {
                        renderNode(world.getChild(i), world.composite());
                }
        }

        void renderNode(Node node, float[] parent) {
                if (node == null || !node.isRenderingEnabled()) {
                        return;
                }
                float[] world = new float[16];
                Transform.multiply(parent, node.composite(), world);
                if (node instanceof Mesh) {
                        Mesh mesh = (Mesh) node;
                        for (int i = 0; i < mesh.getSubmeshCount(); i++) {
                                renderMesh(mesh.vertexBuffer(), mesh.indexBuffer(i),
                                                mesh.appearance(i), world);
                        }
                } else if (node instanceof Sprite3D) {
                        renderSprite((Sprite3D) node, world);
                } else if (node instanceof Group) {
                        Group group = (Group) node;
                        for (int i = 0; i < group.getChildCount(); i++) {
                                renderNode(group.getChild(i), world);
                        }
                }
        }

        void renderMesh(VertexBuffer vertices, IndexBuffer indices, Appearance appearance, float[] model) {
                if (vertices == null || indices == null) {
                        return;
                }
                int[] triangles = indices.triangleIndices();
                if (triangles.length < 3) {
                        return;
                }
                Texture2D texture = appearance == null ? null : appearance.texture(0);
                Material material = appearance == null ? null : appearance.getMaterial();
                int materialColor = material == null ? 0xFFFFFFFF : material.getColor(Material.DIFFUSE);

                for (int i = 0; i + 2 < triangles.length; i += 3) {
                        Projected a = project(vertices, triangles[i], model);
                        Projected b = project(vertices, triangles[i + 1], model);
                        Projected c = project(vertices, triangles[i + 2], model);
                        if (a == null || b == null || c == null) {
                                continue;
                        }
                        shade(a, vertices, triangles[i], appearance, materialColor);
                        shade(b, vertices, triangles[i + 1], appearance, materialColor);
                        shade(c, vertices, triangles[i + 2], appearance, materialColor);
                        Projected[] clipped = new Projected[4];
                        int count = clipNear(a, b, c, clipped);
                        for (int j = 0; j < count; j++) {
                                toScreen(clipped[j]);
                        }
                        for (int j = 1; j + 1 < count; j++) {
                                triangle(clipped[0], clipped[j], clipped[j + 1], texture);
                        }
                }
        }

        private Projected project(VertexBuffer buffer, int vertex, float[] model) {
                VertexArray positions = buffer.positions();
                if (positions == null || vertex >= positions.getVertexCount()) {
                        return null;
                }
                float scale = buffer.positionScale();
                float[] bias = buffer.positionBias();
                float x = positions.getComponent(vertex, 0) * scale + bias[0];
                float y = positions.getComponent(vertex, 1) * scale + bias[1];
                float z = positions.getComponent(vertex, 2) * scale + bias[2];
                float w = 1f;

                float wx = model[0] * x + model[4] * y + model[8] * z + model[12] * w;
                float wy = model[1] * x + model[5] * y + model[9] * z + model[13] * w;
                float wz = model[2] * x + model[6] * y + model[10] * z + model[14] * w;

                float vx = view[0] * wx + view[4] * wy + view[8] * wz + view[12];
                float vy = view[1] * wx + view[5] * wy + view[9] * wz + view[13];
                float vz = view[2] * wx + view[6] * wy + view[10] * wz + view[14];
                float vw = view[3] * wx + view[7] * wy + view[11] * wz + view[15];

                float cx = projection[0] * vx + projection[4] * vy + projection[8] * vz + projection[12] * vw;
                float cy = projection[1] * vx + projection[5] * vy + projection[9] * vz + projection[13] * vw;
                float cz = projection[2] * vx + projection[6] * vy + projection[10] * vz + projection[14] * vw;
                float cw = projection[3] * vx + projection[7] * vy + projection[11] * vz + projection[15] * vw;
                Projected p = new Projected();
                p.cx = cx;
                p.cy = cy;
                p.cz = cz;
                p.cw = cw;
                p.nx = model[0] * 0f + model[4] * 0f + model[8] * 0f;
                if (buffer.normals() != null) {
                        float nx = buffer.normals().getNormalized(vertex, 0);
                        float ny = buffer.normals().getNormalized(vertex, 1);
                        float nz = buffer.normals().getNormalized(vertex, 2);
                        p.nx = model[0] * nx + model[4] * ny + model[8] * nz;
                        p.ny = model[1] * nx + model[5] * ny + model[9] * nz;
                        p.nz = model[2] * nx + model[6] * ny + model[10] * nz;
                } else {
                        p.nx = p.ny = p.nz = 0f;
                }
                if (buffer.texCoords(0) != null) {
                        float tu = buffer.texCoords(0).getComponent(vertex, 0) * buffer.texScale(0)
                                        + buffer.texBias(0)[0];
                        float tv = buffer.texCoords(0).getComponent(vertex, 1) * buffer.texScale(0)
                                        + buffer.texBias(0)[1];
                        p.u = tu;
                        p.v = tv;
                } else {
                        p.u = 0f;
                        p.v = 0f;
                }
                return p;
        }

        private int clipNear(Projected a, Projected b, Projected c, Projected[] out) {
                Projected[] triangle = new Projected[]{a, b, c};
                int count = 0;
                for (int i = 0; i < 3; i++) {
                        Projected current = triangle[i];
                        Projected next = triangle[(i + 1) % 3];
                        boolean currentIn = current.cw > 0.00001f;
                        boolean nextIn = next.cw > 0.00001f;
                        if (currentIn) {
                                out[count++] = current;
                        }
                        if (currentIn != nextIn) {
                                float t = (0.00001f - current.cw) / (next.cw - current.cw);
                                if (t < 0f) t = 0f;
                                if (t > 1f) t = 1f;
                                out[count++] = interpolate(current, next, t);
                        }
                }
                return count;
        }

        private Projected interpolate(Projected a, Projected b, float t) {
                Projected p = new Projected();
                p.cx = a.cx + (b.cx - a.cx) * t;
                p.cy = a.cy + (b.cy - a.cy) * t;
                p.cz = a.cz + (b.cz - a.cz) * t;
                p.cw = a.cw + (b.cw - a.cw) * t;
                p.u = a.u + (b.u - a.u) * t;
                p.v = a.v + (b.v - a.v) * t;
                p.r = a.r + (b.r - a.r) * t;
                p.g = a.g + (b.g - a.g) * t;
                p.b = a.b + (b.b - a.b) * t;
                p.a = a.a + (b.a - a.a) * t;
                return p;
        }

        private void toScreen(Projected p) {
                p.sx = vpX + (p.cx / p.cw * 0.5f + 0.5f) * vpW;
                p.sy = vpY + (1f - (p.cy / p.cw * 0.5f + 0.5f)) * vpH;
                p.z = p.cz / p.cw;
                p.w = p.cw;
        }

        private void shade(Projected p, VertexBuffer buffer, int vertex, Appearance appearance,
                           int materialColor) {
                float r = ((materialColor >> 16) & 0xFF) / 255f;
                float g = ((materialColor >> 8) & 0xFF) / 255f;
                float b = (materialColor & 0xFF) / 255f;

                if (buffer.colors() != null) {
                        r *= buffer.colors().getColor(vertex, 0);
                        g *= buffer.colors().getColor(vertex, 1);
                        b *= buffer.colors().getColor(vertex, 2);
                }

                float lr = 0.2f;
                float lg = 0.2f;
                float lb = 0.2f;
                for (int i = 0; i < lights.size(); i++) {
                        Object[] entry = (Object[]) lights.elementAt(i);
                        if (entry == null) {
                                continue;
                        }
                        Light light = (Light) entry[0];
                        Transform transform = (Transform) entry[1];
                        float ci = light.getIntensity();
                        int lc = light.getColor();
                        float cr = ((lc >> 16) & 0xFF) / 255f * ci;
                        float cg = ((lc >> 8) & 0xFF) / 255f * ci;
                        float cb = (lc & 0xFF) / 255f * ci;
                        if (light.getMode() == Light.AMBIENT) {
                                lr += cr;
                                lg += cg;
                                lb += cb;
                        } else {
                                float dx = -transform.matrix[8];
                                float dy = -transform.matrix[9];
                                float dz = -transform.matrix[10];
                                float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                                if (len == 0f) {
                                        continue;
                                }
                                dx /= len;
                                dy /= len;
                                dz /= len;
                                float dot = p.nx * dx + p.ny * dy + p.nz * dz;
                                if (dot < 0f) {
                                        dot = 0f;
                                }
                                lr += cr * dot;
                                lg += cg * dot;
                                lb += cb * dot;
                        }
                }

                p.r = clamp(r * lr + ((materialColor >> 16) & 0xFF) / 255f * 0.15f);
                p.g = clamp(g * lg + ((materialColor >> 8) & 0xFF) / 255f * 0.15f);
                p.b = clamp(b * lb + (materialColor & 0xFF) / 255f * 0.15f);
                p.a = 1f;
        }

        private void triangle(Projected a, Projected b, Projected c, Texture2D texture) {
                int minX = (int) Math.floor(Math.min(a.sx, Math.min(b.sx, c.sx)));
                int maxX = (int) Math.ceil(Math.max(a.sx, Math.max(b.sx, c.sx)));
                int minY = (int) Math.floor(Math.min(a.sy, Math.min(b.sy, c.sy)));
                int maxY = (int) Math.ceil(Math.max(a.sy, Math.max(b.sy, c.sy)));
                minX = Math.max(0, Math.max(minX, vpX));
                minY = Math.max(0, Math.max(minY, vpY));
                maxX = Math.min(width - 1, Math.min(maxX, vpX + vpW - 1));
                maxY = Math.min(height - 1, Math.min(maxY, vpY + vpH - 1));

                float area = edge(a, b, c.sx, c.sy);
                if (Math.abs(area) < 0.00001f) {
                        return;
                }
                for (int y = minY; y <= maxY; y++) {
                        for (int x = minX; x <= maxX; x++) {
                                float w0 = edge(b, c, x + 0.5f, y + 0.5f) / area;
                                float w1 = edge(c, a, x + 0.5f, y + 0.5f) / area;
                                float w2 = edge(a, b, x + 0.5f, y + 0.5f) / area;
                                if (w0 < 0f || w1 < 0f || w2 < 0f) {
                                        continue;
                                }
                                float z = w0 * a.z + w1 * b.z + w2 * c.z;
                                int index = y * width + x;
                                if (z >= depth[index]) {
                                        continue;
                                }
                                float r = w0 * a.r + w1 * b.r + w2 * c.r;
                                float g = w0 * a.g + w1 * b.g + w2 * c.g;
                                float bl = w0 * a.b + w1 * b.b + w2 * c.b;
                                float alpha = w0 * a.a + w1 * b.a + w2 * c.a;
                                if (texture != null) {
                                        int tex = texture.sample(w0 * a.u + w1 * b.u + w2 * c.u,
                                                        w0 * a.v + w1 * b.v + w2 * c.v);
                                        float tr = ((tex >> 16) & 0xFF) / 255f;
                                        float tg = ((tex >> 8) & 0xFF) / 255f;
                                        float tb = (tex & 0xFF) / 255f;
                                        r *= tr;
                                        g *= tg;
                                        bl *= tb;
                                        alpha *= ((tex >>> 24) & 0xFF) / 255f;
                                }
                                if (alpha <= 0f) {
                                        continue;
                                }
                                int argb = ((int) (alpha * 255f) << 24)
                                                | ((int) (clamp(r) * 255f) << 16)
                                                | ((int) (clamp(g) * 255f) << 8)
                                                | (int) (clamp(bl) * 255f);
                                depth[index] = z;
                                if (alpha >= 0.999f) {
                                        color[index] = argb;
                                } else {
                                        color[index] = blend(color[index], argb, (int) (alpha * 255f));
                                }
                        }
                }
        }

        private void renderSprite(Sprite3D sprite, float[] model) {
                Image2D image = sprite.image();
                if (image == null) {
                        return;
                }
                Texture2D texture = new Texture2D(image);
                Projected a = new Projected();
                Projected b = new Projected();
                Projected c = new Projected();
                Projected d = new Projected();
                float[] p = new float[]{-0.5f, -0.5f, 0f, 1f};
                setSprite(a, model, p, 0f, 1f);
                setSprite(b, model, new float[]{0.5f, -0.5f, 0f, 1f}, 1f, 1f);
                setSprite(c, model, new float[]{0.5f, 0.5f, 0f, 1f}, 1f, 0f);
                setSprite(d, model, new float[]{-0.5f, 0.5f, 0f, 1f}, 0f, 0f);
                triangle(a, b, c, texture);
                triangle(a, c, d, texture);
        }

        private void setSprite(Projected p, float[] model, float[] v, float u, float tv) {
                p.sx = 0f;
                p.sy = 0f;
                p.z = 0f;
                p.w = 1f;
                p.r = p.g = p.b = p.a = 1f;
                p.u = u;
                p.v = tv;
                // Sprites in games are usually screen-aligned HUD elements.
                p.sx = vpX + (v[0] * 0.5f + 0.5f) * vpW;
                p.sy = vpY + (v[1] * 0.5f + 0.5f) * vpH;
        }

        private static float edge(Projected a, Projected b, float x, float y) {
                return (x - a.sx) * (b.sy - a.sy) - (y - a.sy) * (b.sx - a.sx);
        }

        private static int blend(int dst, int src, int alpha) {
                int sa = alpha;
                int da = 255 - sa;
                int r = (((src >> 16) & 0xFF) * sa + ((dst >> 16) & 0xFF) * da) / 255;
                int g = (((src >> 8) & 0xFF) * sa + ((dst >> 8) & 0xFF) * da) / 255;
                int b = ((src & 0xFF) * sa + (dst & 0xFF) * da) / 255;
                return 0xFF000000 | (r << 16) | (g << 8) | b;
        }

        private static float clamp(float v) {
                return v < 0f ? 0f : v > 1f ? 1f : v;
        }

        private static float[] identity() {
                float[] m = new float[16];
                m[0] = m[5] = m[10] = m[15] = 1f;
                return m;
        }

        private static final class Projected {
                float cx;
                float cy;
                float cz;
                float cw;
                float sx;
                float sy;
                float z;
                float w;
                float u;
                float v;
                float r;
                float g;
                float b;
                float a;
                float nx;
                float ny;
                float nz;
        }
}
