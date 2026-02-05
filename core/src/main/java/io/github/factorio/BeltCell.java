package io.github.factorio;

public class BeltCell {
    public final int x;
    public final int y;
    public final boolean cross;
    public Direction direction;
    public BeltItem primary;
    public BeltItem secondary;

    public BeltCell(int x, int y, Direction direction, boolean cross) {
        this.x = x;
        this.y = y;
        this.direction = direction;
        this.cross = cross;
    }

    public boolean canPlace(BeltItem item, BeltItem nextPrimary, BeltItem nextSecondary) {
        if (!cross) return nextPrimary == null;
        if (nextPrimary == null) return true;
        if (nextSecondary == null) {
            return nextPrimary.direction.isHorizontal() != item.direction.isHorizontal();
        }
        return false;
    }
}
