package com.killclaude.playground;

import net.minecraft.world.level.block.Block;

/** The plain half of a {@link Station}, for a board with nothing special about it. */
public abstract class BasicStation implements Station {
    private final String id;
    private final String title;
    private final District district;
    private final int order;
    private final Block colour;

    protected BasicStation(String id, String title, District district, int order, Block colour) {
        this.id = id;
        this.title = title;
        this.district = district;
        this.order = order;
        this.colour = colour;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public District district() {
        return district;
    }

    @Override
    public int order() {
        return order;
    }

    @Override
    public Block colour() {
        return colour;
    }
}
