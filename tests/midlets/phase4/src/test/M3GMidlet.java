package test;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Graphics;
import javax.microedition.m3g.Appearance;
import javax.microedition.m3g.Background;
import javax.microedition.m3g.Camera;
import javax.microedition.m3g.CompositingMode;
import javax.microedition.m3g.Graphics3D;
import javax.microedition.m3g.Image2D;
import javax.microedition.m3g.IndexBuffer;
import javax.microedition.m3g.Light;
import javax.microedition.m3g.Material;
import javax.microedition.m3g.Mesh;
import javax.microedition.m3g.PolygonMode;
import javax.microedition.m3g.Texture2D;
import javax.microedition.m3g.Transform;
import javax.microedition.m3g.TriangleStripArray;
import javax.microedition.m3g.VertexArray;
import javax.microedition.m3g.VertexBuffer;
import javax.microedition.midlet.MIDlet;

import x2me.port.Native;

public class M3GMidlet extends MIDlet {
        private final class SceneCanvas extends Canvas {
                private final Graphics3D g3d = Graphics3D.getInstance();
                private final Camera camera = new Camera();
                private final Mesh cube;
                private final Background background = new Background();
                private final Transform cameraTransform = new Transform();
                private final Transform model = new Transform();
                private int frames;

                SceneCanvas() {
                        setFullScreenMode(true);
                        camera.setPerspective(45f, (float) getWidth() / getHeight(), 0.1f, 100f);
                        cameraTransform.postTranslate(0f, 0f, 3f);

                        short[] positions = new short[]{
                                        -1000, -1000, 1000, 1000, -1000, 1000,
                                        1000, 1000, 1000, -1000, 1000, 1000,
                                        -1000, -1000, -1000, 1000, -1000, -1000,
                                        1000, 1000, -1000, -1000, 1000, -1000
                        };
                        VertexArray vp = new VertexArray(8, 3, 2);
                        vp.set(0, 8, positions);
                        VertexBuffer vertices = new VertexBuffer();
                        vertices.setPositions(vp, 0.001f, null);

                        short[] uvs = new short[]{
                                        0, 0, 1000, 0, 1000, 1000, 0, 1000,
                                        0, 0, 1000, 0, 1000, 1000, 0, 1000
                        };
                        VertexArray uv = new VertexArray(8, 2, 2);
                        uv.set(0, 8, uvs);
                        vertices.setTexCoords(0, uv, 0.001f, null);

                        int[] indices = new int[]{
                                        0, 1, 2, 0, 2, 3,
                                        4, 6, 5, 4, 7, 6,
                                        0, 3, 7, 0, 7, 4,
                                        1, 5, 6, 1, 6, 2,
                                        3, 2, 6, 3, 6, 7,
                                        0, 4, 5, 0, 5, 1
                        };
                        int[] strips = new int[12];
                        for (int i = 0; i < strips.length; i++) {
                                strips[i] = 3;
                        }
                        IndexBuffer triangles = new TriangleStripArray(indices, strips);

                        byte[] texels = new byte[]{
                                        (byte) 255, 0, 0, (byte) 255,
                                        0, (byte) 255, 0, (byte) 255,
                                        0, 0, (byte) 255, (byte) 255,
                                        (byte) 255, (byte) 255, 0, (byte) 255
                        };
                        Image2D image = new Image2D(Image2D.RGBA, 2, 2);
                        image.set(0, 0, 2, 2, texels);
                        Texture2D texture = new Texture2D(image);
                        texture.setWrapping(Texture2D.WRAP_REPEAT, Texture2D.WRAP_REPEAT);

                        Material material = new Material();
                        material.setColor(Material.DIFFUSE, 0xFFFFFFFF);
                        PolygonMode polygon = new PolygonMode();
                        polygon.setCulling(PolygonMode.CULL_NONE);
                        CompositingMode compositing = new CompositingMode();
                        compositing.setDepthTestEnable(true);
                        Appearance appearance = new Appearance();
                        appearance.setMaterial(material);
                        appearance.setTexture(0, texture);
                        appearance.setPolygonMode(polygon);
                        appearance.setCompositingMode(compositing);

                        cube = new Mesh(vertices, new IndexBuffer[]{triangles},
                                        new Appearance[]{appearance});
                        background.setColor(0xFF101830);
                        model.postRotate(24f, 1f, 1f, 0.2f);

                        Light ambient = new Light();
                        ambient.setMode(Light.AMBIENT);
                        ambient.setColor(0xFFFFFF);
                        ambient.setIntensity(1.0f);
                        g3d.addLight(ambient, new Transform());
                        Light light = new Light();
                        light.setMode(Light.DIRECTIONAL);
                        light.setColor(0xFFFFFF);
                        light.setIntensity(1.5f);
                        g3d.addLight(light, new Transform());
                        g3d.setCamera(camera, cameraTransform);

                        TestSupport.log("m3g-props=" + Graphics3D.getProperties().get("renderer"));
                        TestSupport.log("m3g-camera=" + camera.getProjection((Transform) null));
                        TestSupport.log("m3g-mesh=" + cube.getSubmeshCount() + " vertices="
                                        + vertices.getVertexCount());
                }

                protected void paint(Graphics g) {
                        g3d.bindTarget(g);
                        g3d.setViewport(0, 0, getWidth(), getHeight());
                        g3d.clear(background);
                        g3d.render(cube, model);
                        g3d.releaseTarget();

                        g.setColor(0xFFFFFFFF);
                        g.drawString("M3G " + frames, 4, 4, Graphics.LEFT | Graphics.TOP);
                        if (++frames == 12) {
                                TestSupport.log("m3g-render=ok");
                                Native.quit();
                        }
                }
        }

        public void startApp() {
                Display.getDisplay(this).setCurrent(new SceneCanvas());
        }

        public void pauseApp() {
        }

        public void destroyApp(boolean unconditional) {
        }
}
