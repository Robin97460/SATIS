package io.github.factorio;

public class OutputFilterBuilding extends Building {
    private ResourceType filterType;

    public OutputFilterBuilding(int x, int y, Direction direction) {
        super(x, y, BuildingType.OUTPUT_FILTER, 1, 1, direction, 0, 0);
    }

    @Override
    public void onTick(float tickSeconds) {
    }

    public void setFilterType(ResourceType filterType) {
        this.filterType = filterType;
    }

    public ResourceType getFilterType() {
        return filterType;
    }
}
