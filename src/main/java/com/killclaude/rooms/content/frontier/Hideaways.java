package com.killclaude.rooms.content.frontier;

import com.killclaude.combat.Move;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;

/**
 * The Frontier's six secrets, two for each move (docs/ROOMS_AND_PUZZLES.md §2d). Each is seen from a path and lets you out without a move.
 *
 * <p><b>Leap:</b> from the water tower to the bank's roof, and from the trestle to the Landing ({@link Canyon}). <b>Wall Kick:</b> up the alley
 * between the stage line and the hotel, and up the Squeeze to a ledge. <b>Slam:</b> the saloon's cellar hatch, and a grave on Boot Hill.
 */
final class Hideaways {
    private Hideaways() {}

    private static final int F = Frontier.FLOOR;
    /** The water tower's middle. It stands 18 west of the bank's back wall, which is what a Leap crosses. */
    static final int TOWER_X = -40, TOWER_Z = 105, TANK_TOP = F + 16;
    private static final int LOFT = F + 8;

    /** Whether nothing else may grow or stand here. */
    static boolean near(int x, int z) {
        return Math.hypot(x - TOWER_X, z - TOWER_Z) < 7 || Math.hypot(x + 27, z - 91) < 7;
    }

    static void build(Site site, Sculpt s, Land land) {
        tower(site, s);
        alley(site, s);
        cellar(site, s, "saloon_cellar", -27, 90, F, Blocks.BROWN_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS);
        for (int z = 93; z <= 95; z++) s.set(-29, F - 5, z, Sculpt.facing(Blocks.BARREL, Direction.EAST));
        s.set(-29, F - 4, 94, Sculpt.facing(Blocks.BARREL, Direction.EAST));
        grave(site, s, land);
        ledge(site, s);
    }

    /** On four legs behind the general store, with the ladder he meant to add: it is there now, and the note is still up. */
    private static void tower(Site site, Sculpt s) {
        int x = TOWER_X, z = TOWER_Z;
        s.box(x - 4, F - 2, z - 4, x + 4, F, z + 4, Mesa.EARTH);
        s.clear(x - 4, F + 1, z - 4, x + 4, TANK_TOP + 6, z + 4);
        for (int dx : new int[] {-2, 2}) for (int dz : new int[] {-2, 2}) s.box(x + dx, F + 1, z + dz, x + dx, F + 10, z + dz, Blocks.STRIPPED_SPRUCE_LOG);
        for (int y : new int[] {F + 4, F + 8}) for (int k = -1; k <= 1; k++) for (int side : new int[] {-2, 2}) {
            s.set(x + k, y, z + side, Blocks.SPRUCE_FENCE);
            s.set(x + side, y, z + k, Blocks.SPRUCE_FENCE);
        }
        s.box(x - 3, F + 11, z - 3, x + 3, F + 11, z + 3, Blocks.SPRUCE_PLANKS);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
            for (int y = F + 12; y <= TANK_TOP; y++) s.set(x + dx, y, z + dz, y == F + 13 || y == TANK_TOP ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
        }
        // The ladder, on a fifth leg of its own.
        s.box(x + 2, F + 1, z, x + 2, F + 10, z, Blocks.STRIPPED_SPRUCE_LOG);
        s.set(x + 3, F + 11, z, Sculpt.AIR);
        Street.ladder(s, x + 3, F + 1, TANK_TOP, z, Direction.EAST);
        s.sign(x + 4, F + 1, z - 1, Direction.EAST, "killclaude.sign.frontier.ladder", 3);
        s.set(x, TANK_TOP + 1, z - 2, Blocks.LANTERN);
        // On the bank's roof, by the gap in its wall.
        s.set(Street.BANK_BACK + 4, Street.BANK_ROOF + 1, 103, Blocks.LANTERN);
        site.secret("bank_roof", Street.BANK_BACK + 2, Street.BANK_ROOF + 1, 105, Direction.WEST, Move.LEAP);
        site.camera("water_tower", x + 14, F + 6, z + 14, x, F + 12, z).camera("from_tower", x, TANK_TOP + 3, z, Street.BANK_BACK, Street.BANK_ROOF, 105);
    }

    /** Two walls with two blocks between them, and a loft over the way in with a barred window onto the street: its chest is seen from below. */
    private static void alley(Site site, Sculpt s) {
        int z = Street.ALLEY_Z, face = 7, top = F + Street.ALLEY_HIGH;
        for (int d = 0; d <= Street.ALLEY_DEEP; d++) {
            int x = face + d;
            s.box(x, F, z, x, F, z + 1, Mesa.EARTH);
            s.box(x, F + 1, z, x, top, z + 1, Blocks.SPRUCE_PLANKS);
            if (d <= 7) s.clear(x, F + 1, z, x, F + 3, z + 1);
        }
        // Up between the walls at its end, and the loft back towards the street.
        for (int d = 6; d <= 7; d++) s.clear(face + d, F + 1, z, face + d, LOFT + 3, z + 1);
        for (int d = 1; d <= 5; d++) {
            s.clear(face + d, LOFT + 1, z - 1, face + d, LOFT + 3, z + 1);
            s.box(face + d, LOFT, z - 1, face + d, LOFT + 4, z - 2, Blocks.SPRUCE_PLANKS);
            s.clear(face + d, LOFT + 1, z - 1, face + d, LOFT + 3, z - 1);
        }
        s.box(face, LOFT + 1, z, face, LOFT + 2, z + 1, Blocks.IRON_BARS);
        s.set(face + 5, LOFT + 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        s.set(face + 7, F, z, Blocks.OCHRE_FROGLIGHT);
        site.secret("alley_loft", face + 3, LOFT + 1, z, Direction.WEST, Move.WALL_KICK);
        site.camera("alley", -2, F + 3, z + 0.5, face + 3, F + 7, z + 0.5);
    }

    /** A cracked lid with light under it, over a hollow with a ladder out. */
    private static void cellar(Site site, Sculpt s, String id, int x, int z, int ground, net.minecraft.world.level.block.Block lid, net.minecraft.world.level.block.Block crack) {
        int floor = ground - 6;
        s.box(x - 3, floor - 1, z - 3, x + 3, ground - 1, z + 6, Mesa.SOIL);
        s.box(x - 2, floor, z - 1, x + 2, floor, z + 5, Blocks.SPRUCE_PLANKS);
        s.clear(x - 2, floor + 1, z - 1, x + 2, floor + 4, z + 5);
        s.clear(x - 1, floor + 5, z - 1, x + 1, ground + 3, z + 1);
        Street.ladder(s, x, floor + 1, ground - 1, z - 1, Direction.SOUTH);
        s.box(x - 2, ground, z - 2, x + 2, ground, z + 2, Blocks.DARK_OAK_PLANKS);
        s.box(x - 1, ground, z - 1, x + 1, ground, z + 1, lid);
        s.set(x, ground, z, crack);
        site.lid(id, x - 1, ground, z - 1, x + 1, ground, z + 1);
        for (int side = -2; side <= 2; side += 4) s.set(x + side, floor + 1, z + 5, Blocks.LANTERN);
        s.set(x, floor + 4, z + 2, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        site.route(x, floor + 1, z, x, ground + 1, z - 2);
        site.secret(id, x, floor + 1, z + 3, Direction.NORTH, Move.SLAM);
    }

    /** One grave on Boot Hill sounds hollow. */
    private static void grave(Site site, Sculpt s, Land land) {
        int x = -152, z = -29, g = land.top(x, -24);
        s.box(x - 3, g - 3, z - 3, x + 3, g, z + 3, Mesa.ROCK);
        cellar(site, s, "hollow_grave", x, z, g, Blocks.GRAY_STAINED_GLASS, Blocks.WHITE_STAINED_GLASS);
        s.box(x, g + 1, z - 3, x, g + 3, z - 3, Blocks.SPRUCE_FENCE);
        s.set(x - 1, g + 2, z - 3, Blocks.SPRUCE_FENCE);
        s.set(x + 1, g + 2, z - 3, Blocks.SPRUCE_FENCE);
        s.sign(x + 2, g + 1, z - 2, Direction.SOUTH, "killclaude.sign.frontier.grave_hollow", 2);
    }

    /** Halfway along the Squeeze a hollow in the wall, nine up, with a lamp in it. */
    private static void ledge(Site site, Sculpt s) {
        int y = Frontier.YARD + 10;
        double cx = 38.5 + 0.76 * 5, cz = -183.5 + 0.65 * 5;
        s.carve(Sdf.sphere(cx, y + 1.5, cz, 3.2).and(Sdf.box(cx - 5, y, cz - 5, cx + 5, y + 5, cz + 5)));
        int x = (int) Math.floor(cx), z = (int) Math.floor(cz);
        s.box(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, Mesa.ROCK);
        s.set(x, y - 1, z, Blocks.OCHRE_FROGLIGHT);
        site.secret("squeeze_ledge", x, y, z, Direction.WEST, Move.WALL_KICK);
        site.camera("squeeze_ledge", 36, Frontier.YARD + 2.6, -180, cx, y + 1, cz);
    }
}
