package com.killclaude.rooms.content.cold_storage;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * Chest spots and lost Subagent spots in Cold Storage (docs/layers/NEW_WORLD.md §3).
 *
 * <p>About 30 predetermined chest spots on flat ground, each seen from a path, with enough room
 * cleared around every spot for LARGE and GOLDEN chests.
 */
final class ColdFinds {
    private ColdFinds() {}

    private record Spot(String id, int x, int z, Direction facing, Site.Reach reach) {}

    /** Predetermined chest spots on flat snow/ice seen from the snow paths. */
    private static final List<Spot> SPOTS = List.of(
            // South shore & entry
            new Spot("entry_west", -14, 114, Direction.EAST, Site.Reach.PLAIN),
            new Spot("entry_east", 14, 114, Direction.WEST, Site.Reach.PLAIN),
            new Spot("cocoa_south", -20, 118, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("fort_north", 34, 73, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("fort_east", 26, 104, Direction.WEST, Site.Reach.PLAIN),
            new Spot("south_east_shore", 76, 86, Direction.WEST, Site.Reach.PLAIN),
            new Spot("south_west_shore", -40, 69, Direction.EAST, Site.Reach.PLAIN),
            new Spot("west_door_south", -84, 72, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("east_door_south", 86, 78, Direction.NORTH, Site.Reach.PLAIN),
            // Lake south & shrines
            new Spot("spine_west", -13, 76, Direction.EAST, Site.Reach.PLAIN),
            new Spot("spine_east", 13, 76, Direction.WEST, Site.Reach.PLAIN),
            new Spot("reroll_south", -16, 68, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("reroll_west", -36, 60, Direction.EAST, Site.Reach.PLAIN),
            new Spot("shop_south", -44, 52, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("shop_north", -46, 26, Direction.EAST, Site.Reach.PLAIN),
            new Spot("mountain_south", 32, 48, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("mountain_east", 54, 34, Direction.WEST, Site.Reach.PLAIN),
            new Spot("east_loop_mid", 68, 52, Direction.WEST, Site.Reach.PLAIN),
            // Mid lake, Snow Globe & Ice Hotel approaches
            new Spot("globe_south", 62, 10, Direction.WEST, Site.Reach.PLAIN),
            new Spot("globe_approach", 58, -4, Direction.WEST, Site.Reach.PLAIN),
            new Spot("hotel_south", -62, 6, Direction.EAST, Site.Reach.PLAIN),
            new Spot("hotel_approach", -68, -26, Direction.EAST, Site.Reach.PLAIN),
            new Spot("lake_west_edge", -78, 36, Direction.EAST, Site.Reach.DETOUR),
            new Spot("lake_east_edge", 78, 28, Direction.WEST, Site.Reach.DETOUR),
            // North lake, ship flanks & glacier approaches
            new Spot("ship_south_west", -28, -36, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("ship_south_east", 28, -36, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("ship_bow_west", -56, -48, Direction.EAST, Site.Reach.PLAIN),
            new Spot("ship_stern_east", 56, -42, Direction.WEST, Site.Reach.PLAIN),
            new Spot("north_road_east", 60, -68, Direction.WEST, Site.Reach.DETOUR),
            new Spot("north_road_west", -38, -88, Direction.EAST, Site.Reach.DETOUR));

    /**
     * The room each chest needs, as x0, z0, x1, z1: no house goes there. The town was built first and the chests cut into it after,
     * so the two beside the way in stood in the walls of the first houses (james, 2026-12-29: "its really noticiable").
     */
    static List<int[]> rooms() {
        return SPOTS.stream().map(s -> new int[] {s.x - 3, s.z - 3, s.x + 3, s.z + 3}).toList();
    }

    static boolean near(int x, int z, int r) {
        return SPOTS.stream().anyMatch(s -> Math.abs(s.x - x) <= r + 1 && Math.abs(s.z - z) <= r + 1);
    }

    static void build(Site site, Land land) {
        Sculpt s = site.sculpt;
        for (Spot spot : SPOTS) {
            int y = land.top(spot.x, spot.z);
            if (y == Land.NONE) continue;
            // Level a clean 3x3 pad and clear 3 blocks above so LARGE and GOLDEN chests always fit.
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    s.set(spot.x + dx, y, spot.z + dz, Blocks.SNOW_BLOCK);
                    s.clear(spot.x + dx, y + 1, spot.z + dz, spot.x + dx, y + 3, spot.z + dz);
                }
            }
            Halls.chestFront(s, spot.x, y + 1, spot.z, spot.facing);
            site.lootChest(spot.id, spot.x, y + 1, spot.z, spot.facing, spot.reach);
        }

        // Quiet corners for a lost Subagent (docs/SUBAGENTS.md §4).
        lost(site, s, land, "shore_west", -64, 86, -68, 82);
        lost(site, s, land, "shore_east", 70, 92, 74, 88);
        lost(site, s, land, "lake_west", -42, 16, -46, 12);
        lost(site, s, land, "lake_east", 46, 12, 50, 8);
    }

    private static void lost(Site site, Sculpt s, Land land, String id, int x, int z, int bx, int bz) {
        int y = land.top(x, z), by = land.top(bx, bz);
        if (y == Land.NONE || by == Land.NONE) return;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                s.box(x + dx, y - 2, z + dz, x + dx, y, z + dz, Blocks.SNOW_BLOCK);
                s.clear(x + dx, y + 1, z + dz, x + dx, y + 3, z + dz);
            }
        }
        s.box(bx, by - 2, bz, bx, by, bz, Blocks.SNOW_BLOCK);
        s.clear(bx, by + 1, bz, bx, by + 3, bz);
        site.lost(id, x, y + 1, z, bx, by + 1, bz);
    }
}
