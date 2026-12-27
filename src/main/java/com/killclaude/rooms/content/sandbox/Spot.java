package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Building on a plot in its own terms, so that a plot can move or turn and what stands on it follows: {@code out} is towards the
 * people who come, {@code right} is to the right of somebody who stands there and looks out, {@code up} counts from the feet.
 */
record Spot(Plot plot) {
    static Spot of(String id) {
        return new Spot(Sandbox.plot(id));
    }

    Direction faces() {
        return plot.faces();
    }

    /** Which way {@code right} goes. */
    Direction side() {
        return plot.faces().getClockWise();
    }

    int feet() {
        return plot.y() + 1;
    }

    int x(int out, int right) {
        return plot.x() + faces().getStepX() * out + side().getStepX() * right;
    }

    int z(int out, int right) {
        return plot.z() + faces().getStepZ() * out + side().getStepZ() * right;
    }

    BlockPos at(int out, int up, int right) {
        return new BlockPos(x(out, right), feet() + up, z(out, right));
    }

    /** The middle of that block, at its floor. */
    Vec3 mid(double out, double up, double right) {
        return new Vec3(plot.x() + 0.5 + faces().getStepX() * out + side().getStepX() * right, feet() + up, plot.z() + 0.5 + faces().getStepZ() * out + side().getStepZ() * right);
    }

    /** What fills one block of a {@link #each}. */
    interface Put {
        void at(int x, int y, int z, int out, int up, int right);
    }

    void each(int out0, int up0, int right0, int out1, int up1, int right1, Put put) {
        for (int out = out0; out <= out1; out++) for (int up = up0; up <= up1; up++) for (int right = right0; right <= right1; right++) put.at(x(out, right), feet() + up, z(out, right), out, up, right);
    }

    void clear(Sculpt s, int out0, int up0, int right0, int out1, int up1, int right1) {
        each(out0, up0, right0, out1, up1, right1, (x, y, z, out, up, right) -> s.set(x, y, z, Sculpt.AIR));
    }
}
