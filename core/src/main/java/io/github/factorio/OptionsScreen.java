package io.github.factorio;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

public class OptionsScreen implements Screen {
    private final Game game;
    private Stage stage;
    private BitmapFont font;
    private Texture buttonUp;
    private Texture buttonOver;
    private Texture buttonDown;
    private Texture background;

    public OptionsScreen(Game game) {
        this.game = game;
    }

    @Override
    public void show() {
        stage = new Stage(new ScreenViewport());
        Gdx.input.setInputProcessor(stage);

        font = new BitmapFont();
        font.getData().setScale(1.1f);

        background = createBackgroundTexture();
        buttonUp = createTexture(new Color(0.18f, 0.35f, 0.36f, 1f));
        buttonOver = createTexture(new Color(0.24f, 0.45f, 0.46f, 1f));
        buttonDown = createTexture(new Color(0.12f, 0.25f, 0.26f, 1f));

        Label.LabelStyle titleStyle = new Label.LabelStyle(font, Color.WHITE);
        Label title = new Label("Options", titleStyle);
        title.setFontScale(1.6f);

        Label.LabelStyle infoStyle = new Label.LabelStyle(font, new Color(0.75f, 0.82f, 0.86f, 1f));
        Label info = new Label("Placeholder pour les reglages audio, video et commandes.", infoStyle);
        info.setFontScale(0.9f);

        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.font = font;
        buttonStyle.fontColor = Color.WHITE;
        buttonStyle.up = new TextureRegionDrawable(new TextureRegion(buttonUp));
        buttonStyle.over = new TextureRegionDrawable(new TextureRegion(buttonOver));
        buttonStyle.down = new TextureRegionDrawable(new TextureRegion(buttonDown));

        TextButton backButton = new TextButton("Retour", buttonStyle);
        backButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                game.setScreen(new MenuScreen(game));
            }
        });

        Table table = new Table();
        table.setFillParent(true);
        table.center();
        table.add(title).padBottom(16f).row();
        table.add(info).padBottom(40f).row();
        table.add(backButton).width(220f).height(54f);

        Image backgroundImage = new Image(new TextureRegionDrawable(new TextureRegion(background)));
        backgroundImage.setFillParent(true);

        stage.addActor(backgroundImage);
        stage.addActor(table);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.08f, 0.1f, 0.12f, 1f);
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
        Gdx.input.setInputProcessor(null);
    }

    @Override
    public void dispose() {
        if (stage != null) stage.dispose();
        if (font != null) font.dispose();
        if (background != null) background.dispose();
        if (buttonUp != null) buttonUp.dispose();
        if (buttonOver != null) buttonOver.dispose();
        if (buttonDown != null) buttonDown.dispose();
    }

    private Texture createTexture(Color color) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        return texture;
    }

    private Texture createBackgroundTexture() {
        int width = 4;
        int height = 4;
        Pixmap pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        Color base = new Color(0.07f, 0.09f, 0.11f, 1f);
        Color accent = new Color(0.1f, 0.14f, 0.16f, 1f);
        pixmap.setColor(base);
        pixmap.fill();
        pixmap.setColor(accent);
        for (int i = 0; i < width; i++) {
            pixmap.drawPixel(i, i);
        }
        Texture texture = new Texture(pixmap);
        pixmap.dispose();
        texture.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
        return texture;
    }
}
