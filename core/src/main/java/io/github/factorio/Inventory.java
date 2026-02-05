package io.github.factorio;

import java.util.EnumMap;
import java.util.Map;

public class Inventory {
    private final EnumMap<ResourceType, Integer> items = new EnumMap<>(ResourceType.class);
    private final int capacity;

    public Inventory(int capacity) {
        this.capacity = capacity;
    }

    public int get(ResourceType type) {
        return items.getOrDefault(type, 0);
    }

    public int getTotal() {
        int total = 0;
        for (int value : items.values()) {
            total += value;
        }
        return total;
    }

    public boolean canAdd(ResourceType type, int amount) {
        if (capacity <= 0) return true;
        return getTotal() + amount <= capacity;
    }

    public boolean add(ResourceType type, int amount) {
        if (!canAdd(type, amount)) return false;
        items.put(type, get(type) + amount);
        return true;
    }

    public boolean has(ResourceType type, int amount) {
        return get(type) >= amount;
    }

    public boolean remove(ResourceType type, int amount) {
        if (!has(type, amount)) return false;
        int next = get(type) - amount;
        if (next <= 0) items.remove(type);
        else items.put(type, next);
        return true;
    }

    public ResourceType firstType() {
        for (Map.Entry<ResourceType, Integer> entry : items.entrySet()) {
            if (entry.getValue() != null && entry.getValue() > 0) return entry.getKey();
        }
        return null;
    }

    public void clear() {
        items.clear();
    }
}
