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
 * The specimen room (ROOM_KIT §12 step 3): not a room to play, a catalogue of the kit. Every bay
 * role is pinned on the north wall, every prop stands along the south wall, and it has a split
 * level, a pit and two ceiling types, so one look shows what a kit does with all of them.
 */
public final class Specimen implements RoomDef {
    private final String id;
    private final float depth;
    private final float dress;
    private Zone pit;

    /**
     * @param depth 0.0 for the kit as it looks by the hall, 1.0 for the capstone end
     * @param dress automatic dressing density on the walls the room does not dress by hand
     */
    public Specimen(String id, float depth, float dress) {
        this.id = id;
        this.depth = depth;
        this.dress = dress;
    }

    @Override
    public RoomMeta meta() {
        return RoomMeta.of(id).layers(LayerType.values()).depth(depth)
                .unique("Every bay and prop of the kit in one room, in a fixed order");
    }

    @Override
    public void shape(Shell s) {
        Zone main = s.zone("main", Shape.rect(30, 17)).floor(0).ceiling(7, Roles.Ceiling.COFFERED).dress(dress);
        Zone upper = s.zone("upper", Shape.rect(12, 17).at(30, 0)).floor(2).ceiling(9, Roles.Ceiling.SKYLIGHT).dress(dress);
        pit = s.zone("pit", Shape.rect(6, 5).at(12, 5)).floor(0).ceiling(7, Roles.Ceiling.COFFERED).pit(4);

        s.socket("in", main, Direction.SOUTH, 13);
        s.socket("out", upper, Direction.EAST, 7);

        // The catalogue: one of each bay, left to right.
        s.wall(main, Direction.NORTH)
                .pin(Roles.Bay.ALCOVE, 2).pin(Roles.Bay.WINDOW, 8).pin(Roles.Bay.LIGHT, 14)
                .pin(Roles.Bay.FEATURE_A, 20).pin(Roles.Bay.FEATURE_B, 26);
        // Plain panels behind the props.
        s.wall(main, Direction.SOUTH)
                .pin(Roles.Bay.PLAIN, 2).pin(Roles.Bay.PLAIN, 8).pin(Roles.Bay.PLAIN, 20).pin(Roles.Bay.PLAIN, 26);
    }

    @Override
    public void build(RoomBuilder b) {
        b.pit(pit, "south_ledge", 14, 0, 11);
        b.camera("door", 14, 2, 15, 14, 2, 0);
        b.camera("bays_left", 8, 2, 12, 8, 3, -1);
        b.camera("bays_right", 22, 2, 12, 22, 3, -1);
        b.camera("props", 14, 2, 3, 14, 1, 17);
        b.camera("upper", 40, 4, 8, 0, 1, 8);

        // Two steps up to the upper level, three wide.
        for (int z = 7; z <= 9; z++) {
            b.stairs(28, 0, z, Direction.EAST);
            b.set(29, 0, z, Slot.PLATFORM);
            b.stairs(29, 1, z, Direction.EAST);
        }

        // Every prop, along the south wall. They face north, so "left" is east.
        b.prop(Roles.Prop.TABLE, 3, 0, 16, Direction.NORTH);
        b.prop(Roles.Prop.STORAGE, 9, 0, 16, Direction.NORTH);
        b.prop(Roles.Prop.SEAT, 6, 0, 16, Direction.NORTH);
        b.prop(Roles.Prop.MACHINE, 21, 0, 16, Direction.NORTH);
        b.prop(Roles.Prop.GREENERY, 18, 0, 16, Direction.NORTH);
        b.prop(Roles.Prop.SIGNAGE, 27, 0, 16, Direction.NORTH);
        b.prop(Roles.Prop.CLUTTER, 25, 0, 16, Direction.NORTH);
    }
}
