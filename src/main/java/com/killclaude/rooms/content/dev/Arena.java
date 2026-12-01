package com.killclaude.rooms.content.dev;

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
 * The M1 test arena rebuilt as a kit room (ROOM_KIT §12 step 5), to check that a kit room plays
 * like what already plays well: the same spawn ring, tall pillars near the middle, low cover on
 * the axes and see-through blocks further out. 47 wide, a block under the M1 arena's 48 (user,
 * 2026-11-30: the 53-wide first version was too big). 47 is eight whole panels, so the middle of a
 * wall is a pilaster and each door takes the panel beside it: the two doors are three blocks off
 * centre, on opposite sides.
 */
public final class Arena implements RoomDef {
    private static final int SIZE = 47, C = 23;
    private static final double RING = 16.0;
    private static final int SLOTS = 16;

    @Override
    public RoomMeta meta() {
        return RoomMeta.of("dev/arena").type(RoomMeta.Type.COMBAT).layers(LayerType.values()).difficulty(1)
                .unique("The M1 test arena as a room: a marked spawn ring around four tall pillars");
    }

    @Override
    public void shape(Shell s) {
        Zone floor = s.zone("floor", Shape.rect(SIZE, SIZE)).floor(0).ceiling(12, Roles.Ceiling.SKYLIGHT).flatFloor().dress(0);
        s.socket("in", floor, Direction.SOUTH, C - 4);
        s.socket("out", floor, Direction.NORTH, C + 2);
    }

    @Override
    public void build(RoomBuilder b) {
        // Floor marks: a centre lamp in a ring, and the spawn ring with a lamp at every slot.
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                double dist = Math.hypot(x - C, z - C);
                if (Math.abs(dist - 3.0) < 0.5 || Math.abs(dist - RING) < 0.5) b.set(x, -1, z, Slot.FLOOR_EDGE);
            }
        }
        b.set(C, -1, C, Slot.LIGHT);
        for (int i = 0; i < SLOTS; i++) {
            double angle = i * 2 * Math.PI / SLOTS;
            int x = C + (int) Math.round(RING * Math.cos(angle)), z = C + (int) Math.round(RING * Math.sin(angle));
            b.set(x, -1, z, Slot.LIGHT);
            b.spawn(x, 0, z);
        }
        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            b.spawn(C + (int) Math.round(11 * Math.cos(angle)), 5, C + (int) Math.round(11 * Math.sin(angle))).air();
        }

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                // Tall 2x2 pillars near the middle: full cover, too high to climb with a double jump.
                b.fill(C + sx * 6, 0, C + sz * 6, C + sx * 7, 3, C + sz * 7, Slot.PILLAR);
                // Further out: a low block with glass on top, cover you can see through.
                b.fill(C + sx * 16, 0, C + sz * 16, C + sx * 17, 0, C + sz * 17, Slot.RIM);
                b.fill(C + sx * 16, 1, C + sz * 16, C + sx * 17, 1, C + sz * 17, Slot.GLASS);
                b.spawn(C + sx * 21, 0, C + sz * 21).turret();
            }
        }
        // Low walls on the four axes: cover from ground-level shots that can be jumped.
        for (int side = -1; side <= 1; side += 2) {
            b.fill(C - 1, 0, C + side * 10, C + 1, 0, C + side * 10, Slot.RIM);
            b.fill(C + side * 10, 0, C - 1, C + side * 10, 0, C + 1, Slot.RIM);
            b.pickup(C + side * 12, 0, C);
        }

        b.chest(C, 0, 4);
        // On top of a pillar: out of reach of a double jump, so it takes another way up.
        b.chest(C + 6, 4, C + 6).hide();

        b.camera("hero", C, 3, SIZE - 5, C, 2, C);
        b.camera("corner", 3, 9, 3, C, 0, C);
        b.camera("pillars", C - 12, 2, C, C + 7, 2, C);
    }
}
