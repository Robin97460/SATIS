package io.github.factorio;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class Recipe {
    public final String id;
    public final String label;
    public final EnumMap<ResourceType, Integer> inputs;
    public final ResourceType output;
    public final int outputAmount;
    public final float timeSeconds;
    public final int unlockTier;

    public Recipe(String id, String label, Map<ResourceType, Integer> inputs, ResourceType output, int outputAmount, float timeSeconds, int unlockTier) {
        this.id = id;
        this.label = label;
        this.inputs = new EnumMap<>(ResourceType.class);
        this.inputs.putAll(inputs);
        this.output = output;
        this.outputAmount = outputAmount;
        this.timeSeconds = timeSeconds;
        this.unlockTier = unlockTier;
    }

    public Map<ResourceType, Integer> getInputs() {
        return Collections.unmodifiableMap(inputs);
    }
}
