package io.github.factorio;

public class ConstructorBuilding extends Building {
    public ConstructorBuilding(int x, int y, Direction direction) {
        super(x, y, BuildingType.CONSTRUCTOR, BuildingType.CONSTRUCTOR.size, BuildingType.CONSTRUCTOR.size, direction, 8, 8);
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
