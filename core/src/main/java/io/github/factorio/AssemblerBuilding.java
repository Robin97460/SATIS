package io.github.factorio;

public class AssemblerBuilding extends Building {
    public AssemblerBuilding(int x, int y, Direction direction) {
        super(x, y, BuildingType.ASSEMBLER, BuildingType.ASSEMBLER.size, BuildingType.ASSEMBLER.size, direction, 10, 6);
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
