package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What a run finds on the land besides its branches (README §3, §4): the general store, a chuck wagon for food, the shrines, the
 * big chest at the camp, places for chests and for a lost Subagent, and what Claude stops to look at.
 *
 * <p>A first cut: everything a run needs is here and works, and most of it is a pad of boards with the thing on it.
 */
final class Places {
    private Places() {}

    private static final int F = Frontier.FLOOR;

    /** Where a chest can stand: {x, z, which way it faces (0 south, 1 west, 2 north, 3 east), how far off the way it is (0 plain, 1 a detour, 2 hidden)}. */
    private static final int[][] CHESTS = {
            // Behind the street, both sides.
            {-30, 150, 3, 0}, {28, 150, 1, 0}, {-30, 104, 3, 0}, {30, 112, 1, 0}, {-28, 70, 3, 0}, {26, 66, 1, 0}, {-12, 40, 0, 0}, {12, 36, 0, 0},
            // Round the station, along the line, by the camp and the corral.
            {-30, -28, 0, 0}, {40, -14, 1, 0}, {-40, 14, 3, 0}, {-60, 12, 0, 1}, {-120, -12, 0, 1}, {-170, 14, 0, 1}, {-78, 48, 3, 0}, {-128, 140, 3, 0}, {-60, 120, 0, 0},
            // Boot Hill, the mine, the tall spot, the Long Hall and the Squeeze.
            {-140, 58, 3, 1}, {-112, -98, 0, 1}, {-48, -58, 0, 1}, {4, -100, 0, 1}, {34, -134, 1, 1}, {36, -122, 0, 2}, {48, -190, 0, 2},
            // Down the riverbed and out east and south.
            {70, -62, 0, 1}, {120, -42, 0, 1}, {170, -18, 1, 2}, {60, 20, 0, 0}, {100, 152, 1, 1}, {150, 150, 1, 2}, {40, 172, 1, 0}, {-50, 172, 3, 0}, {-150, 150, 3, 2},
            {-190, 80, 3, 2}, {190, -60, 1, 2}};
    private static final Direction[] FACES = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
    /** Quiet corners: {x, z, x of the letterbox, z of the letterbox}. */
    private static final int[][] LOST = {{-64, 150, -60, 150}, {64, 132, 60, 132}, {-100, 60, -96, 60}, {60, -30, 56, -30}, {-30, -70, -26, -70}};

    static void build(Site site, Sculpt s, Land land) {
        shrines(site, s, land);
        camp(site, s, land);
        chests(site, s, land);
        site.sights.put("stop", new Vec3(-3.5, F + 1, 164.5));
        site.sights.put("mast", new Vec3(11.5, Frontier.YARD + 1, 31.5));
    }

    /** Ground at one height round a middle, and nothing over it. */
    private static int pad(Sculpt s, Land land, int x, int z, int r) {
        int g = land.top(x, z);
        if (g == Land.NONE) g = F;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.hypot(dx, dz) > r + 0.3) continue;
            s.box(x + dx, g - 3, z + dz, x + dx, g, z + dz, Mesa.EARTH);
            s.clear(x + dx, g + 1, z + dz, x + dx, g + 6, z + dz);
        }
        return g;
    }

    private static void shrines(Site site, Sculpt s, Land land) {
        // The combat shrine is the corral: a round pen of split rails on packed earth, with a gate at each end.
        int x = -112, z = 124, g = pad(s, land, x, z, 13);
        for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
            if (Math.hypot(dx, dz) > 11.5 || Math.abs(dz) <= 1) continue;
            // The outermost cells of the disc, corners too, so that every rail has a neighbour to join.
            boolean rim = false;
            for (int ax = -1; ax <= 1; ax++) for (int az = -1; az <= 1; az++) rim |= Math.hypot(dx + ax, dz + az) > 11.5;
            if (rim) s.set(x + dx, g + 1, z + dz, Blocks.SPRUCE_FENCE);
        }
        for (int side = -1; side <= 1; side += 2) for (int dz : new int[] {-2, 2}) s.box(x + side * 11, g + 1, z + dz, x + side * 11, g + 3, z + dz, Blocks.STRIPPED_SPRUCE_LOG);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int sx = x + (int) Math.round(Math.cos(a) * 8), sz = z + (int) Math.round(Math.sin(a) * 8);
            spawns.add(i % 4 == 3 ? Site.air(sx, g + 6, sz) : Site.ground(sx, g + 1, sz));
        }
        s.box(x - 1, g + 1, z - 3, x + 1, g + 1, z - 3, Blocks.HAY_BLOCK);
        site.combatShrine("combat", x, g + 1, z, Direction.EAST, spawns);
        // The mountain shrine is on Boot Hill, among crooked crosses with jokes on them. The way up is the fin's own back.
        int hx = -152, hz = -24, hg = pad(s, land, hx, hz, 7);
        // The back of the fin, made sure of: bare rock four wide, never a step of more than one.
        double[][] back = Frontier.BOOT_HILL;
        for (int i = 0; i + 1 < back.length; i++) for (int bz = (int) back[i][1]; bz >= (int) back[i + 1][1]; bz--) {
            double k = (back[i][1] - bz) / (back[i][1] - back[i + 1][1]);
            int cx = (int) Math.round(back[i][0] + (back[i + 1][0] - back[i][0]) * k), top = Math.min(hg, (int) Math.round(back[i][2] + (back[i + 1][2] - back[i][2]) * k));
            for (int bx = cx - 2; bx <= cx + 1; bx++) {
                s.box(bx, top - 3, bz, bx, top, bz, Mesa.ROCK);
                s.clear(bx, top + 1, bz, bx, top + 5, bz);
            }
        }
        site.mountainShrine("mountain", hx, hg + 1, hz, Direction.SOUTH);
        int[][] graves = {{-3, 3}, {3, 2}, {-4, -2}, {4, -3}, {2, 5}};
        for (int i = 0; i < graves.length; i++) {
            int gx = hx + graves[i][0], gz = hz + graves[i][1];
            s.box(gx, hg + 1, gz, gx, hg + 2, gz, Blocks.SPRUCE_FENCE);
            s.set(gx + (i % 2 == 0 ? 1 : -1), hg + 2, gz, Blocks.SPRUCE_FENCE);
            s.set(gx, hg, gz + 1, Blocks.COARSE_DIRT);
            if (i < 3) s.sign(gx, hg + 1, gz + 1, Direction.SOUTH, "killclaude.sign.frontier.grave_" + (i + 1), 3);
        }
    }

    /** The gang's camp keeps the big chest, free once the first wool is in. */
    private static void camp(Site site, Sculpt s, Land land) {
        int x = -72, z = 40, g = pad(s, land, x, z, 4);
        s.box(x - 1, g + 1, z - 1, x + 1, g + 1, z + 1, Blocks.SPRUCE_PLANKS);
        s.set(x, g + 2, z, Sculpt.facing(Blocks.ENDER_CHEST, Direction.EAST));
        site.bigChest = new BlockPos(x, g + 2, z);
        s.set(x + 4, g + 1, z + 3, Blocks.CAMPFIRE);
    }

    private static void chests(Site site, Sculpt s, Land land) {
        Site.Reach[] reach = Site.Reach.values();
        for (int i = 0; i < CHESTS.length; i++) {
            int[] at = CHESTS[i];
            int g = pad(s, land, at[0], at[1], 3);
            Direction faces = FACES[at[2]];
            Halls.chestFront(s, at[0], g + 1, at[1], faces);
            site.lootChest("chest_" + i, at[0], g + 1, at[1], faces, reach[at[3]]);
        }
        for (int i = 0; i < LOST.length; i++) {
            int[] at = LOST[i];
            int g = pad(s, land, at[0], at[1], 3), box = pad(s, land, at[2], at[3], 1);
            site.lost("lost_" + i, at[0], g + 1, at[1], at[2], box + 1, at[3]);
        }
    }
}
