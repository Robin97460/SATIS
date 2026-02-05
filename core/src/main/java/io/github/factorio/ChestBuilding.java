package io.github.factorio;

public class ChestBuilding extends Building {
    public ChestBuilding(int x, int y, Direction direction) {
        super(x, y, BuildingType.CHEST,
            direction.isHorizontal() ? 2 : 1,
            direction.isHorizontal() ? 1 : 2,
            direction,
            0,
            100);
    }

    @Override
    public void onTick(float tickSeconds) {
    }

    @Override
    public boolean canAccept(ResourceType resource) {
        ResourceType existing = output.firstType();
        if (existing != null && existing != resource) return false;
        return output.canAdd(resource, 1);
    }

    @Override
    public boolean accept(ResourceType resource) {
        if (!canAccept(resource)) return false;
        return output.add(resource, 1);
    }

    public boolean remove(ResourceType resource) {
        return output.remove(resource, 1);
    }
}
