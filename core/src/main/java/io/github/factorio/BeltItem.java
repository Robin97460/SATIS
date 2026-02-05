package io.github.factorio;

public class BeltItem {
    public final ResourceType resource;
    public Direction direction;

    public BeltItem(ResourceType resource, Direction direction) {
        this.resource = resource;
        this.direction = direction;
    }
}
