package io.github.factorio;

import com.badlogic.gdx.Game;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends Game {
    public GameScreen currentGameScreen;
    public boolean soundEnabled = true;

    @Override
    public void create() {
        setScreen(new MenuScreen(this));
    }
}
