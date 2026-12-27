package com.killclaude.rooms.content.sandbox;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The ways into the hidden branches: a gate turned out of a small bucket, with a flag and the lift car inside. All four are
 * alike, because any branch can be behind any of them.
 */
final class Doors {
    private Doors() {}

    /** From the middle of the tower to its door, and from there to where you come out. */
    private static final int WALL = 7, OUT = 4;

    static void build(Site site) {
        for (String slot : new String[] {"south", "west", "east", "north"}) door(site, slot, Sandbox.plot("door_" + slot));
    }

    private static void door(Site site, String slot, Plot p) {
        Sculpt s = site.sculpt;
        Look before = s.look;
        s.look = SandboxLook.CASTLE;
        int x = p.x(), z = p.z(), feet = p.y() + 1;
        Direction faces = p.faces(), right = faces.getClockWise();
        String gate = "gate_" + slot;
        Massing.turnedOut(s, x + 0.5, z + 0.5, feet, 13, 7.5, 6, 0);
        Massing.flag(s, x, feet + 13, z, 9, 6, Blocks.WHITE_WOOL);
        Halls.car(s, x, z, feet - 1, faces);
        for (int d = 5; d <= WALL + 3; d++) for (int w = -2; w <= 2; w++) {
            int px = x + faces.getStepX() * d + right.getStepX() * w, pz = z + faces.getStepZ() * d + right.getStepZ() * w;
            s.clear(px, feet, pz, px, feet + 3, pz);
            s.set(px, feet - 1, pz, Blocks.CUT_SANDSTONE);
        }
        Halls.gate(site, s, gate, x + faces.getStepX() * WALL, feet, z + faces.getStepZ() * WALL, faces, true);
        site.slots.add(slot);
        site.portals.add(new Site.Portal(gate, box(x - 2, feet, z - 2, x + 2, feet + 2, z + 2), true, "wing:" + slot));
        site.arrival(gate, x + 0.5 + faces.getStepX() * (WALL + OUT), feet, z + 0.5 + faces.getStepZ() * (WALL + OUT), faces.toYRot());
        site.labels.put(gate, new Vec3(x + 0.5 + faces.getStepX() * (WALL + 1.6), feet + 5.6, z + 0.5 + faces.getStepZ() * (WALL + 1.6)));
        s.look = before;
    }
}
