package com.rocket.stresskbd;

import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.math.Vector3;

public class Key {
    public ModelInstance instance;
    public String label;
    public Vector3 basePos;
    public float pressAnim = 0f;
    public boolean pressed = false;

    public Key(ModelInstance instance, String label, Vector3 basePos) {
        this.instance = instance;
        this.label = label;
        this.basePos = basePos.cpy();
    }
}
