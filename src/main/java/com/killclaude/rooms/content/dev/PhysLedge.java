package com.killclaude.rooms.content.dev;

import com.killclaude.rooms.def.Phys;
import com.killclaude.rooms.def.RoomBuilder;
import com.killclaude.rooms.def.RoomDef;
import com.killclaude.rooms.def.RoomMeta;
import com.killclaude.rooms.kit.LayerType;
import com.killclaude.rooms.kit.Roles;
import com.killclaude.rooms.kit.Slot;
import com.killclaude.rooms.shell.Shape;
import com.killclaude.rooms.shell.Shell;
import com.killclaude.rooms.shell.Zone;
import net.minecraft.core.Direction;

/**
 * Physics test rooms 1 and 2 of 3 (TECH §9, M1c slice 4): one ledge too high to jump, two rooms.
 *
 * <p><b>Tool-free</b> ({@code dev/phys_push}): the ledge is three up. A crate on the floor can be
 * walked into and pushed to the ledge's face: one block of crate plus a double jump is three. A
 * seesaw with a crate holding one end down is a second way up, a ramp toward the ledge.
 *
 * <p><b>Tool Use</b> ({@code dev/phys_tool}): the ledge is four up, so it takes two crates stacked,
 * and the crates sit on top of pillars nobody can jump onto. Tool Use pulls them down and stacks
 * them. A heavy cube on the floor can only be dragged: it is the other possible bottom step.
 */
public final class PhysLedge implements RoomDef {
    private static final int W = 19, D = 13, LEDGE = 6;
    private final boolean tool;
    private final int up;

    public PhysLedge(boolean tool) {
        this.tool = tool;
        this.up = tool ? 4 : 3;
    }

    private String key() {
        return tool ? "phys_tool" : "phys_push";
    }

    @Override
    public RoomMeta meta() {
        RoomMeta meta = RoomMeta.of("dev/" + key()).type(RoomMeta.Type.PUZZLE).layers(LayerType.values())
                .hints("killclaude.room.hint." + key() + ".1", "killclaude.room.hint." + key() + ".2");
        return tool
                ? meta.requires("double_jump", "tool_use").unique("Crates out of reach on pillars: pull them down and stack two to climb")
                : meta.unique("A crate to push and a weighted seesaw: two ways up one ledge, no tool needed");
    }

    @Override
    public void shape(Shell s) {
        Zone ledge = s.zone("ledge", Shape.rect(W, LEDGE)).floor(up).ceiling(up + 6, Roles.Ceiling.COFFERED).dress(0.3f);
        Zone low = s.zone("low", Shape.rect(W, D).at(0, LEDGE)).floor(0).ceiling(up + 6, Roles.Ceiling.SKYLIGHT).dress(0.3f);
        s.socket("in", low, Direction.SOUTH, 8);
        s.socket("out", ledge, Direction.NORTH, 8);
    }

    @Override
    public void build(RoomBuilder b) {
        int face = LEDGE, mid = W / 2;
        // On the ledge's own face, where it is always in reach.
        b.resetButton(W - 3, 1, face, Direction.SOUTH);
        b.hintSign(mid + 3, 0, face + D - 2, Direction.SOUTH, "killclaude.room.sign." + key());
        // The climb the flood fill cannot see: from the floor by the face, over what was moved there, onto the ledge.
        b.keepClear(mid - 3, 0, face, mid + 3, up + 2, face + 2);
        b.route(mid, 0, face + 1, mid, up, face - 1);

        if (tool) {
            for (int side = -1; side <= 1; side += 2) {
                int x = mid + side * 6;
                b.fill(x, 0, face + 6, x, 2, face + 6, Slot.PILLAR);
                Phys.crate(b, x, 3, face + 6);
            }
            Phys.weight(b, mid, 0, face + 8);
        } else {
            Phys.crate(b, mid + 5, 0, face + 7);
            // A plank toward the ledge with a crate on its far end: the near end is up, a ramp.
            int x = mid - 5, z = face + 5;
            Phys.seesaw(b, "seesaw", x, 0, z, Direction.Axis.Z, 3).allow(x, 2, z + 3);
            Phys.crate(b, x, 2, z + 3);
        }

        b.camera("door", mid, 2, face + D - 2, mid, 2, 0);
        b.camera("ledge", mid, up + 2, 1, mid, 0, face + D - 3);
        b.camera("side", 1, 3, face + D - 2, W - 4, 1, face + 2);
    }
}
