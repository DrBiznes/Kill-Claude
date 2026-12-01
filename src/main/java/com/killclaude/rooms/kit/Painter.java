package com.killclaude.rooms.kit;

import com.killclaude.rooms.bake.Canvas;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Writes slots and blocks onto the canvas for one (room, layer type) bake. */
public final class Painter {
    public final Canvas canvas;
    public final LayerKit kit;
    public final long seed;
    /** 0.0 at the hall, 1.0 at the capstone (ROOM_KIT §2c). */
    public final float depth;
    private final SlotTable slots;

    public Painter(Canvas canvas, LayerKit kit, long seed, float depth) {
        this.canvas = canvas;
        this.kit = kit;
        this.seed = seed;
        this.depth = depth;
        this.slots = new SlotTable();
        kit.slots(slots);
        slots.check(kit.getClass().getSimpleName());
    }

    public BlockState pick(Slot slot, int x, int y, int z) {
        return slots.get(slot).at(x, y, z, seed, depth);
    }

    public void set(int x, int y, int z, Slot slot) {
        canvas.set(x, y, z, pick(slot, x, y, z));
    }

    public void set(int x, int y, int z, BlockState state) {
        canvas.set(x, y, z, state);
    }

    public void air(int x, int y, int z) {
        canvas.air(x, y, z);
    }

    public boolean isAir(int x, int y, int z) {
        return canvas.isAir(x, y, z);
    }

    /** A reproducible roll in [0, 1) for this block; {@code salt} separates unrelated rolls. */
    public double roll(int x, int y, int z, int salt) {
        return Mix.unit(Mix.hash(seed + salt * 0x632BE59BD9B4E019L, x, y, z));
    }

    /**
     * @param along direction {@code u} grows in
     * @param in    direction {@code d} grows in: into the room
     */
    public Frame frame(int x, int y, int z, Direction along, Direction in, int width, int height) {
        return new Frame(this, x, y, z, along, in, width, height);
    }
}
