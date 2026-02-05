package io.github.factorio;

import com.badlogic.gdx.graphics.Color;

public enum TileType {
    EMPTY("Vide", new Color(0.08f, 0.1f, 0.12f, 1f)),
    IRON_DEPOSIT("Gisement de fer", new Color(0.32f, 0.36f, 0.4f, 1f)),
    COPPER_DEPOSIT("Gisement de cuivre", new Color(0.46f, 0.28f, 0.18f, 1f)),
    GOLD_DEPOSIT("Gisement d'or", new Color(0.52f, 0.45f, 0.2f, 1f)),
    BLOCKED("Roche", new Color(0.12f, 0.12f, 0.12f, 1f));

    public final String label;
    public final Color color;

    TileType(String label, Color color) {
        this.label = label;
        this.color = color;
    }
}
