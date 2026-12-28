package com.killclaude.rooms.content.branches.wreck;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * What the ship lies on, and the whole copy of it that stands for that. In the ship's own numbers u goes to starboard, v up to the deck and z
 * to the bow, whichever way it lies; (0, 0) is the axis it rolls about.
 */
public enum Side {
    /** The red side is down. */
    PORT(-1),
    KEEL(0),
    /** The green side is down. */
    STARBOARD(1);

    /** How far apart the copies stand, and how high their axis is. */
    static final int APART = 48, AXIS = 12;

    final int step;

    Side(int step) {
        this.step = step;
    }

    /** What it lies on after a roll to one side, or null if it can't go any further that way. */
    Side after(int way) {
        int to = ordinal() + way;
        return to < 0 || to >= values().length ? null : values()[to];
    }

    /** How this copy is turned, in degrees against the clock when you look to the stern. */
    int angle() {
        return -90 * step;
    }

    int x(int u, int v) {
        return step * APART + switch (this) {
            case PORT -> -v;
            case KEEL -> u;
            case STARBOARD -> v;
        };
    }

    int y(int u, int v) {
        return AXIS + switch (this) {
            case PORT -> u;
            case KEEL -> v;
            case STARBOARD -> -u;
        };
    }

    /** Where your feet are on the floor of a hold. */
    int feet() {
        return AXIS - (this == KEEL ? Hull.HIGH : Hull.WIDE);
    }

    /** How far the floor goes to either side of the middle. */
    int half() {
        return this == KEEL ? Hull.WIDE : Hull.HIGH;
    }

    /** The middle of the copy's axis, in the level. */
    Vec3 axis(double z) {
        return new Vec3(step * APART + 0.5, AXIS + 0.5, z);
    }

    /** The same spot of the ship in another copy. */
    Vec3 to(Side other, Vec3 at) {
        Vec3 off = at.subtract(axis(at.z));
        return other.axis(at.z).add(turned(off, other.angle() - angle()));
    }

    /** A way or a distance, turned with the ship. In quarters. */
    static Vec3 turned(Vec3 way, int degrees) {
        return switch (Math.floorMod(degrees, 360)) {
            case 90 -> new Vec3(-way.y, way.x, way.z);
            case 180 -> new Vec3(-way.x, -way.y, way.z);
            case 270 -> new Vec3(way.y, -way.x, way.z);
            default -> way;
        };
    }

    /** Which copy a place in the level belongs to. */
    static Side at(double x) {
        return x < -APART / 2.0 ? PORT : x > APART / 2.0 ? STARBOARD : KEEL;
    }

    /** A block as it lies in this copy: logs turn with the ship, and so does whatever faces somewhere. */
    BlockState turned(BlockState state) {
        if (this == KEEL) return state;
        if (state.hasProperty(BlockStateProperties.AXIS)) {
            return switch (state.getValue(BlockStateProperties.AXIS)) {
                case X -> state.setValue(BlockStateProperties.AXIS, Direction.Axis.Y);
                case Y -> state.setValue(BlockStateProperties.AXIS, Direction.Axis.X);
                case Z -> state;
            };
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction faces = state.getValue(BlockStateProperties.FACING);
            Vec3 way = turned(new Vec3(faces.getStepX(), faces.getStepY(), faces.getStepZ()), angle());
            return state.setValue(BlockStateProperties.FACING, Direction.getNearest(way.x, way.y, way.z));
        }
        return state;
    }
}
