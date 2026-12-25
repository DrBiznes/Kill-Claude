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
 * Physics test room 3 of 3 (TECH §9, M1c slice 4): a small arena with loose cover and a lift. The
 * crates can be shoved, thrown and hidden behind; the lift is the only way up to a gallery where
 * the turrets stand, so the fight has a reason to use it.
 */
public final class PhysArena implements RoomDef {
    private static final int W = 31, D = 25, GALLERY = 6, UP = 4;

    @Override
    public RoomMeta meta() {
        return RoomMeta.of("dev/phys_arena").type(RoomMeta.Type.COMBAT).layers(LayerType.values()).difficulty(1)
                .unique("A lift up to a turret gallery, over a floor of loose crates");
    }

    @Override
    public void shape(Shell s) {
        Zone gallery = s.zone("gallery", Shape.rect(W, GALLERY)).floor(UP).ceiling(10, Roles.Ceiling.COFFERED).dress(0);
        Zone floor = s.zone("floor", Shape.rect(W, D).at(0, GALLERY)).floor(0).ceiling(10, Roles.Ceiling.SKYLIGHT).flatFloor().dress(0);
        s.socket("in", floor, Direction.SOUTH, 14);
        s.socket("out", floor, Direction.EAST, 14);
        s.wall(gallery, Direction.NORTH).pin(Roles.Bay.WINDOW);
    }

    @Override
    public void build(RoomBuilder b) {
        int z0 = GALLERY, cx = W / 2, cz = z0 + D / 2;

        // The lift, against the gallery's face.
        Phys.lift(b, "lift", cx - 1, z0, cx + 1, z0 + 2, 0, UP, 2.0, 3.0);

        // Fixed cover: two tall pillars and two low blocks, so the room is not only loose things.
        for (int side = -1; side <= 1; side += 2) {
            b.fill(cx + side * 8, 0, cz - 1, cx + side * 8 + side, 3, cz, Slot.PILLAR);
            b.fill(cx + side * 4, 0, cz + 6, cx + side * 5, 0, cz + 6, Slot.RIM);
        }

        for (int i = 0; i < 8; i++) {
            double angle = (i + 0.5) * Math.PI / 4;
            b.spawn(cx + (int) Math.round(11 * Math.cos(angle)), 0, cz + (int) Math.round(9 * Math.sin(angle)));
        }
        for (int side = -1; side <= 1; side += 2) {
            b.spawn(cx + side * 5, 4, cz).air();
            b.spawn(cx + side * 11, UP, 2).turret();
            b.pickup(cx + side * 12, 0, cz + 9);
        }
        b.chest(cx, 0, cz + 3);
        // Up the lift: off the obvious route.
        b.chest(cx + 6, UP, 1).hide();

        // Last, so it keeps off everything above.
        Phys.looseCover(b, 3, z0 + 5, W - 4, z0 + D - 5, 0, 9);

        b.camera("hero", cx, 3, z0 + D - 3, cx, 2, z0);
        b.camera("gallery", 3, UP + 2, 3, cx, 0, cz);
        b.camera("lift", cx + 7, 2, z0 + 6, cx, 2, z0 + 1);
    }
}
