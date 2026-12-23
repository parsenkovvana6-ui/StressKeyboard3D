package com.rocket.stresskbd;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;

public class SoundManager {
    private Sound click;

    public SoundManager() {
        click = Gdx.audio.newSound(Gdx.files.internal("click.wav"));
    }

    public void playClick() {
        click.play(0.8f);
    }

    public void dispose() {
        click.dispose();
    }
}
