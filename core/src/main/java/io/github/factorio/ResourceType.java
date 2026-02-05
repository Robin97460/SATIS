package io.github.factorio;

import com.badlogic.gdx.graphics.Color;

public enum ResourceType {
    IRON_ORE("Fer brut", new Color(0.55f, 0.6f, 0.65f, 1f)),
    COPPER_ORE("Cuivre brut", new Color(0.78f, 0.48f, 0.26f, 1f)),
    GOLD_ORE("Or brut", new Color(0.85f, 0.72f, 0.3f, 1f)),
    GOLD_INGOT("Lingot d'or", new Color(0.92f, 0.8f, 0.35f, 1f)),
    IRON_PLATE("Plaque de fer", new Color(0.62f, 0.66f, 0.7f, 1f)),
    COPPER_WIRE("Fil de cuivre", new Color(0.85f, 0.55f, 0.3f, 1f)),
    GEAR("Engrenage", new Color(0.45f, 0.5f, 0.55f, 1f)),
    GOLD_PART("Piece doree", new Color(0.95f, 0.85f, 0.4f, 1f)),
    BASIC_CIRCUIT("Circuit basique", new Color(0.25f, 0.7f, 0.45f, 1f)),
    MECH_MODULE("Module mecanique", new Color(0.3f, 0.58f, 0.62f, 1f)),
    CONTROL_CORE("Noyau de commande", new Color(0.55f, 0.4f, 0.75f, 1f)),
    ADVANCED_PART("Piece avancee", new Color(0.9f, 0.55f, 0.55f, 1f));

    public final String label;
    public final Color color;

    ResourceType(String label, Color color) {
        this.label = label;
        this.color = color;
    }
}
