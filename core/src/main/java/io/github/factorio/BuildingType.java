package io.github.factorio;

import com.badlogic.gdx.graphics.Color;

public enum BuildingType {
    MINE("Mine", 3, new Color(0.52f, 0.46f, 0.22f, 1f), 0),
    FOUNDRY("Fonderie", 3, new Color(0.78f, 0.45f, 0.2f, 1f), 1),
    CONSTRUCTOR("Constructeur", 3, new Color(0.25f, 0.58f, 0.6f, 1f), 0),
    ASSEMBLER("Assembleur", 4, new Color(0.48f, 0.3f, 0.62f, 1f), 1),
    HQ("QG", 5, new Color(0.25f, 0.3f, 0.35f, 1f), 0),
    CHEST("Coffre", 2, new Color(0.48f, 0.35f, 0.2f, 1f), 0),
    OUTPUT_FILTER("Filtre sortie", 1, new Color(0.2f, 0.55f, 0.52f, 1f), 0),
    BELT("Tapis", 1, new Color(0.35f, 0.4f, 0.45f, 1f), 0),
    BELT_CROSS("Croisement", 1, new Color(0.55f, 0.5f, 0.35f, 1f), 1);

    public final String label;
    public final int size;
    public final Color color;
    public final int unlockTier;

    BuildingType(String label, int size, Color color, int unlockTier) {
        this.label = label;
        this.size = size;
        this.color = color;
        this.unlockTier = unlockTier;
    }
}
