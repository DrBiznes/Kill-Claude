package com.killclaude.playground;

import com.killclaude.world.ArenaLayout;
import com.killclaude.world.Playground;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The parts of the playground: the menu's tabs, and where they are on the map if they have a place of their own. The map is in docs/dev/PLAYGROUND.md. */
public enum District {
    /** Where you arrive. */
    PLAZA("Start", new Vec3(0, Playground.STAND_Y, -46), 0, new Area(-16, -57, 15, -32)),
    /** The four worlds of a run: a page for each, one for its branches, and what belongs to a single world. */
    WORLDS("Worlds and bosses"),
    /** You shoot east. */
    WEAPONS("Weapon range", new Vec3(66, Playground.STAND_Y, -44), -90, new Area(46, -62, 118, -27)),
    LOOT("Items and loot", new Vec3(30.5, Playground.STAND_Y, -47), 0, new Area(17, -57, 45, -32)),
    /** Between the plaza and the arena, and the arena itself. */
    ENEMIES("Enemy lab", new Vec3(0, Playground.STAND_Y, -29.5), 0, new Area(-24, -31, 23, -24), new Area(ArenaLayout.MIN, ArenaLayout.MIN, ArenaLayout.MAX, ArenaLayout.MAX)),
    MOVES("Moves", new Vec3(59.5, Playground.STAND_Y, -20.5), 0, new Area(27, -26, 88, 28)),
    HOOKSHOT("Hookshot range", new Vec3(-41, Playground.STAND_Y, -22), 0, new Area(-50, -26, -26, 24)),
    PHYSICS("Physics yard", new Vec3(-29, Playground.STAND_Y, -44.5), 90, new Area(-64, -62, -17, -28)),
    PLATFORMS("Platforms", new Vec3(-25, Playground.STAND_Y, 49), -90, new Area(-42, 25, 24, 70)),
    /** In front of the pad where baked rooms are stamped, north of the plaza. */
    ROOMS("Rooms and map", new Vec3(0, Playground.STAND_Y, -58), 180, new Area(-30, -120, 30, -58)),
    /** The hub and everybody who lives there. */
    HUB("The hub"),
    /** The way home and the last fight. */
    ENDING("The ending"),
    /** New features, most with ground of their own. */
    PLOTS("New things");

    public final String title;
    /** Where you arrive, and which way you look. Null if its only ground is its stations' plots. */
    final @Nullable Vec3 arrive;
    final float yaw;
    final List<Area> areas;

    District(String title, @Nullable Vec3 arrive, float yaw, Area... areas) {
        this.title = title;
        this.arrive = arrive;
        this.yaw = yaw;
        this.areas = List.of(areas);
    }

    District(String title) {
        this(title, null, 0);
    }

    /** Blocks, both ends included. */
    record Area(int x0, int z0, int x1, int z1) {
        boolean has(double x, double z) {
            return x >= x0 && x < x1 + 1 && z >= z0 && z < z1 + 1;
        }
    }
}
