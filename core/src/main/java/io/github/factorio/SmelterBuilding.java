package io.github.factorio;

public class SmelterBuilding extends Building {
    public SmelterBuilding(int x, int y, Direction direction, Recipe recipe) {
        super(x, y, BuildingType.FOUNDRY, BuildingType.FOUNDRY.size, BuildingType.FOUNDRY.size, direction, 6, 6);
        this.recipe = recipe;
    }

    @Override
    public void onTick(float tickSeconds) {
        if (recipe == null) return;
        if (!output.canAdd(recipe.output, recipe.outputAmount)) return;
        if (!hasAllInputs()) {
            progressSeconds = 0f;
            return;
        }
        progressSeconds += tickSeconds;
        if (progressSeconds >= recipe.timeSeconds) {
            progressSeconds = 0f;
            consumeInputs();
            output.add(recipe.output, recipe.outputAmount);
        }
    }

    @Override
    public boolean canAccept(ResourceType resource) {
        return recipe != null && recipe.inputs.containsKey(resource);
    }
}
