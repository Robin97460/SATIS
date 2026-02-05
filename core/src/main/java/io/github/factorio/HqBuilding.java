package io.github.factorio;

public class HqBuilding extends Building {
    private int tier;

    public HqBuilding(int x, int y) {
        super(x, y, BuildingType.HQ, BuildingType.HQ.size, BuildingType.HQ.size, Direction.RIGHT, 0, 0);
        this.tier = 0;
    }

    @Override
    public void onTick(float tickSeconds) {
    }

    public int getTier() {
        return tier;
    }

    public void setTier(int tier) {
        this.tier = tier;
    }

    public boolean store(ResourceType resource) {
        return output.add(resource, 1);
    }

    public boolean remove(ResourceType resource) {
        return output.remove(resource, 1);
    }

    @Override
    public boolean canAccept(ResourceType resource) {
        return output.canAdd(resource, 1);
    }
}
