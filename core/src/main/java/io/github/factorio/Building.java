package io.github.factorio;

public abstract class Building {
    public final int x;
    public final int y;
    public final BuildingType type;
    public final int width;
    public final int height;
    public final Direction direction;
    protected final Inventory input;
    protected final Inventory output;
    protected float progressSeconds;
    protected Recipe recipe;

    protected Building(int x, int y, BuildingType type, int width, int height, Direction direction, int inputCapacity, int outputCapacity) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.width = width;
        this.height = height;
        this.direction = direction;
        this.input = new Inventory(inputCapacity);
        this.output = new Inventory(outputCapacity);
    }

    public abstract void onTick(float tickSeconds);

    public boolean canAccept(ResourceType resource) {
        return false;
    }

    public boolean accept(ResourceType resource) {
        if (!canAccept(resource)) return false;
        return input.add(resource, 1);
    }

    public boolean hasOutput() {
        return output.getTotal() > 0;
    }

    public ResourceType peekOutput() {
        return output.firstType();
    }

    public boolean removeOutput(ResourceType type) {
        return output.remove(type, 1);
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public void setRecipe(Recipe recipe) {
        this.recipe = recipe;
        this.progressSeconds = 0f;
        this.input.clear();
    }

    public boolean isInside(int cellX, int cellY) {
        return cellX >= x && cellX < x + width && cellY >= y && cellY < y + height;
    }

    protected boolean hasAllInputs() {
        if (recipe == null) return false;
        for (ResourceType type : recipe.inputs.keySet()) {
            int required = recipe.inputs.get(type);
            if (!input.has(type, required)) return false;
        }
        return true;
    }

    protected void consumeInputs() {
        for (ResourceType type : recipe.inputs.keySet()) {
            int required = recipe.inputs.get(type);
            input.remove(type, required);
        }
    }
}
