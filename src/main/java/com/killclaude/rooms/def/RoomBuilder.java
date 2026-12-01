package com.killclaude.rooms.def;

import com.killclaude.rooms.kit.Frame;
import com.killclaude.rooms.kit.Painter;
import com.killclaude.rooms.kit.Roles;
import com.killclaude.rooms.kit.Slot;
import com.killclaude.rooms.shell.ShellResult;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The bespoke pass' tools (ROOM_KIT §4a). Positions are room-local; {@code y} is where feet go, so
 * the block under a zone's floor height is its floor. Markers, controllers and physics pieces
 * arrive with ROOM_KIT §12 steps 5 and 5b.
 */
public final class RoomBuilder {
    private final Painter p;
    public final ShellResult shell;

    public RoomBuilder(Painter p, ShellResult shell) {
        this.p = p;
        this.shell = shell;
    }

    public void set(int x, int y, int z, Slot slot) {
        p.set(x, y, z, slot);
    }

    /** Both corners are included. */
    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Slot slot) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) p.set(x, y, z, slot);
            }
        }
    }

    public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) p.air(x, y, z);
            }
        }
    }

    /** A mechanism block or one of our own blocks: the same in every skin. Not for decoration. */
    public void block(int x, int y, int z, BlockState state) {
        p.set(x, y, z, state);
    }

    /** A kit stair you climb by walking in direction {@code up}. */
    public void stairs(int x, int y, int z, Direction up) {
        p.set(x, y, z, p.kit.stairs().defaultBlockState().setValue(StairBlock.FACING, up));
    }

    /**
     * Places one of the kit's props. ({@code x}, {@code y}, {@code z}) is its left end as you look at
     * it, on the floor.
     *
     * @param facing the way the prop faces: away from the wall behind it
     */
    public void prop(Roles.Prop role, int x, int y, int z, Direction facing) {
        int[] size = p.kit.propSize(role);
        if (size == null) return;
        Frame frame = p.frame(x, y, z, facing.getCounterClockWise(), facing, size[0], size[2]);
        p.kit.prop(role, frame);
    }
}
