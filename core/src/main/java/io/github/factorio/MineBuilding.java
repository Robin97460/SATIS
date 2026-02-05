package io.github.factorio;

public class MineBuilding extends Building {
    private final ResourceType oreType;
    private final float intervalSeconds;

    public MineBuilding(int x, int y, Direction direction, ResourceType oreType, float intervalSeconds) {
        super(x, y, BuildingType.MINE, BuildingType.MINE.size, BuildingType.MINE.size, direction, 0, 8);
        this.oreType = oreType;
        this.intervalSeconds = intervalSeconds;
    }

    @Override
    public void onTick(float tickSeconds) {
        if (!output.canAdd(oreType, 1)) return;
        progressSeconds += tickSeconds;
        if (progressSeconds >= intervalSeconds) {
            progressSeconds = 0f;
            output.add(oreType, 1);
        }
    }
}
