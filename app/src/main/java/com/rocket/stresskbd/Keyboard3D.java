package com.rocket.stresskbd;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.collision.BoundingBox;
import com.badlogic.gdx.math.collision.Ray;
import com.badlogic.gdx.utils.Array;

public class Keyboard3D extends ApplicationAdapter {

    private PerspectiveCamera camera;
    private ModelBatch modelBatch;
    private Environment environment;
    private SpriteBatch hud;
    private BitmapFont font;

    private Array<Key> keys = new Array<>();
    private Array<ModelInstance> instances = new Array<>();
    private SoundManager sound;

    private int pressCount = 0;

    private float azimuth = 0f;
    private float elevation = 25f;
    private float radius = 9f;
    private Vector3 target = new Vector3(0, 0.3f, 0);

    private boolean dragging = false;
    private float lastX, lastY;
    private float touchStartX, touchStartY;
    private boolean moved = false;

    private Model keyModel;

    @Override
    public void create() {
        modelBatch = new ModelBatch();
        hud = new SpriteBatch();
        font = new BitmapFont();
        font.getData().setScale(2f);

        sound = new SoundManager();

        camera = new PerspectiveCamera(60,
            Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near = 0.1f;
        camera.far = 100f;

        environment = new Environment();
        environment.set(new ColorAttribute(
            ColorAttribute.AmbientLight, 0.6f, 0.6f, 0.6f, 1f));
        environment.add(new DirectionalLight()
            .set(1f, 1f, 1f, -1f, -1f, -0.5f));

        ModelBuilder mb = new ModelBuilder();

        keyModel = mb.createBox(1f, 0.4f, 1f,
            new Material(ColorAttribute.createDiffuse(Color.LIGHT_GRAY)),
            VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);

        Model base = mb.createBox(8.5f, 0.3f, 5f,
            new Material(ColorAttribute.createDiffuse(Color.DARK_GRAY)),
            VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        ModelInstance baseInst = new ModelInstance(base);
        baseInst.transform.setTranslation(0, -0.35f, 0);
        instances.add(baseInst);

        String[] rows = {
            "1234567",
            "QWERTYU",
            "ASDFGHJ",
            "ZXCVBNM"
        };

        float startX = -(7 - 1) * 0.55f;
        float startZ = -1.6f;

        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            for (int c = 0; c < row.length(); c++) {
                float x = startX + c * 1.1f;
                float z = startZ + r * 1.1f;

                ModelInstance mi = new ModelInstance(keyModel);
                Vector3 pos = new Vector3(x, 0f, z);
                mi.transform.setTranslation(pos);

                Key k = new Key(mi, String.valueOf(row.charAt(c)), pos);
                keys.add(k);
                instances.add(mi);
            }
        }

        updateCamera();
    }

    private void updateCamera() {
        float az = (float) Math.toRadians(azimuth);
        float el = (float) Math.toRadians(elevation);

        float x = target.x + radius * (float)(Math.cos(el) * Math.sin(az));
        float y = target.y + radius * (float)Math.sin(el);
        float z = target.z + radius * (float)(Math.cos(el) * Math.cos(az));

        camera.position.set(x, y, z);
        camera.lookAt(target);
        camera.update();
    }

    @Override
    public void render() {
        Gdx.gl.glViewport(0, 0,
            Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.gl.glClearColor(0.08f, 0.1f, 0.15f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        handleTouch();
        animateKeys();

        modelBatch.begin(camera);
        modelBatch.render(instances, environment);
        modelBatch.end();

        hud.begin();
        font.setColor(Color.WHITE);
        font.draw(hud, "Нажатий: " + pressCount, 30,
            Gdx.graphics.getHeight() - 30);
        hud.end();
    }

    private void handleTouch() {
        if (!Gdx.input.isTouched()) {
            if (dragging && !moved) {
                checkClickOnRelease();
            }
            dragging = false;
            moved = false;
            return;
        }

        float x = Gdx.input.getX();
        float y = Gdx.input.getY();

        if (!dragging) {
            dragging = true;
            moved = false;
            lastX = x;
            lastY = y;
            touchStartX = x;
            touchStartY = y;
        } else {
            float dx = x - lastX;
            float dy = y - lastY;

            if (Math.abs(dx) + Math.abs(dy) > 4) {
                moved = true;
            }

            if (moved) {
                azimuth -= dx * 0.3f;
                elevation -= dy * 0.2f;
                elevation = Math.max(5f, Math.min(80f, elevation));
                updateCamera();
            }

            lastX = x;
            lastY = y;
        }
    }

    private void checkClickOnRelease() {
        Ray ray = camera.getPickRay(touchStartX, touchStartY);

        Key best = null;
        float bestDist = Float.MAX_VALUE;

        for (Key k : keys) {
            Vector3 center = k.basePos.cpy().add(0, 0.2f, 0);
            float dist = intersectBox(ray, center, 0.5f, 0.2f, 0.5f);
            if (dist >= 0 && dist < bestDist) {
                bestDist = dist;
                best = k;
            }
        }

        if (best != null) {
            best.pressed = true;
            pressCount++;
            sound.playClick();
        }
    }

    private float intersectBox(Ray ray, Vector3 center,
                               float hx, float hy, float hz) {
        Vector3 min = center.cpy().sub(hx, hy, hz);
        Vector3 max = center.cpy().add(hx, hy, hz);
        BoundingBox box = new BoundingBox(min, max);
        Vector3 intersection = new Vector3();
        if (Intersector.intersectRayBounds(ray, box, intersection)) {
            return ray.origin.dst(intersection);
        }
        return -1f;
    }

    private void animateKeys() {
        float dt = Gdx.graphics.getDeltaTime();

        for (Key k : keys) {
            if (k.pressed) {
                k.pressAnim += dt * 8f;
                if (k.pressAnim >= 1f) {
                    k.pressAnim = 1f;
                    k.pressed = false;
                }
            } else if (k.pressAnim > 0f) {
                k.pressAnim -= dt * 5f;
                if (k.pressAnim < 0f) k.pressAnim = 0f;
            }

            float offsetY = -0.15f * k.pressAnim;
            k.instance.transform.setTranslation(
                k.basePos.x, k.basePos.y + offsetY, k.basePos.z);
        }
    }

    @Override
    public void dispose() {
        modelBatch.dispose();
        hud.dispose();
        font.dispose();
        sound.dispose();
        keyModel.dispose();
    }
}
