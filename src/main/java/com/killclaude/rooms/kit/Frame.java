package com.killclaude.rooms.kit;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * A local drawing frame for a wall bay or a prop, so kit pieces are written once and work on any
 * wall. {@code u} runs along the wall (0 to {@link #w} - 1), {@code v} runs up from the floor (0 to
 * {@link #h} - 1) and {@code d} is depth.
 *
 * <p>For a bay, {@code d = 0} is the wall plane, negative is behind it (the service depth, down to
 * -3) and {@code d = 1} is the bay margin inside the room. For a prop, {@code d = 0} is the row of
 * floor against the wall and larger is further into the room.
 */
public final class Frame {
    /** Directions as seen from inside the room, looking at the wall. */
    public enum Rel { BACK, FRONT, LEFT, RIGHT }

    public final Painter p;
    public final int w, h;
    private final int ox, oy, oz;
    private final Direction along, in;

    Frame(Painter p, int ox, int oy, int oz, Direction along, Direction in, int w, int h) {
        this.p = p;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.along = along;
        this.in = in;
        this.w = w;
        this.h = h;
    }

    public int x(int u, int d) {
        return ox + along.getStepX() * u + in.getStepX() * d;
    }

    public int y(int v) {
        return oy + v;
    }

    public int z(int u, int d) {
        return oz + along.getStepZ() * u + in.getStepZ() * d;
    }

    /** {@code BACK} is into the wall, {@code FRONT} into the room, {@code RIGHT} towards larger {@code u}. */
    public Direction dir(Rel rel) {
        return switch (rel) {
            case BACK -> in.getOpposite();
            case FRONT -> in;
            case LEFT -> along.getOpposite();
            case RIGHT -> along;
        };
    }

    public float depth() {
        return p.depth;
    }

    public void put(int u, int v, int d, Slot slot) {
        p.set(x(u, d), y(v), z(u, d), slot);
    }

    public void put(int u, int v, int d, BlockState state) {
        p.set(x(u, d), y(v), z(u, d), state);
    }

    public void air(int u, int v, int d) {
        p.air(x(u, d), y(v), z(u, d));
    }

    /** Block-entity data for the block at this spot (a sign's text). */
    public void blockEntity(int u, int v, int d, net.minecraft.nbt.CompoundTag tag) {
        p.canvas.blockEntity(x(u, d), y(v), z(u, d), tag);
    }

    public boolean isAir(int u, int v, int d) {
        return p.isAir(x(u, d), y(v), z(u, d));
    }

    public double roll(int u, int v, int d, int salt) {
        return p.roll(x(u, d), y(v), z(u, d), salt);
    }

    /** The same in every skin of the room: for choices that change collision. */
    public double shapeRoll(int u, int v, int d, int salt) {
        return p.shapeRoll(x(u, d), y(v), z(u, d), salt);
    }

    public BlockState pick(Slot slot, int u, int v, int d) {
        return p.pick(slot, x(u, d), y(v), z(u, d));
    }

    /**
     * A kit stair. {@code high} is the side its full-height part is on.
     *
     * @param top upside down, hanging from the block above
     */
    public void stairs(int u, int v, int d, Rel high, boolean top) {
        put(u, v, d, p.kit.stairs().defaultBlockState()
                .setValue(StairBlock.FACING, dir(high))
                .setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM));
    }

    public void slab(int u, int v, int d, boolean top) {
        put(u, v, d, p.kit.slab().defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM));
    }

    /** The middle column. Even widths have two; this is the left one. */
    public int mid() {
        return (w - 1) / 2;
    }
}
