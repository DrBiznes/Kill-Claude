package com.killclaude.rooms.shell;

import com.killclaude.rooms.kit.Roles;

/**
 * A piece of floor plan with its own heights (ROOM_KIT §3a). Heights are room-local: a player
 * standing on the floor has their feet at {@link #floor}, the floor block is one below, and the
 * ceiling block is at {@link #ceiling}.
 */
public final class Zone {
    public final String name;
    public final Shape shape;
    int floor = 0;
    int ceiling = 7;
    int pitDepth = 0;
    Roles.Ceiling ceilingType = Roles.Ceiling.COFFERED;
    boolean flatFloor = false;
    float dress = 0.5f;

    Zone(String name, Shape shape) {
        this.name = name;
        this.shape = shape;
    }

    public Zone floor(int y) {
        this.floor = y;
        return this;
    }

    public Zone ceiling(int y, Roles.Ceiling type) {
        this.ceiling = y;
        this.ceilingType = type;
        return this;
    }

    /** Nothing to stand on: open air down to {@code depth} below {@link #floor}, which stays the level of the rim. */
    public Zone pit(int depth) {
        this.pitDepth = depth;
        return this;
    }

    /** One plain floor block, for combat floors, so ground telegraphs read cleanly. */
    public Zone flatFloor() {
        this.flatFloor = true;
        return this;
    }

    /** How much dressing the zone gets: the chance that a plain wall panel has a prop in front of it. 0 for arenas. */
    public Zone dress(float density) {
        this.dress = density;
        return this;
    }

    public int floor() { return floor; }
    public int ceiling() { return ceiling; }
    public boolean isPit() { return pitDepth > 0; }
    /** The lowest air block of a column. */
    public int lo() { return floor - pitDepth; }
    public Roles.Ceiling ceilingType() { return ceilingType; }
    public boolean isFlatFloor() { return flatFloor; }
    public float dress() { return dress; }
}
