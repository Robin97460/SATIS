package io.github.factorio;

public enum Direction {
    UP(0, 1),
    RIGHT(1, 0),
    DOWN(0, -1),
    LEFT(-1, 0);

    public final int dx;
    public final int dy;

    Direction(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public Direction next() {
        int index = (ordinal() + 1) % values().length;
        return values()[index];
    }

    public boolean isHorizontal() {
        return this == LEFT || this == RIGHT;
    }
}
