package com.killclaude.rooms.content.sandbox;

import com.killclaude.combat.Move;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.style.Halls;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;

/** What there is to find in The Sandbox: chest spots and the secrets that take a move (docs/ROOMS_AND_PUZZLES.md §2d). */
public final class Finds {
    private Finds() {}

    /** Ground of the canyon's floor at its walls, and of the rooms at the top of the two shafts. */
    private static final int FLOOR = Sandbox.CANYON + 1, LOFT = 41;

    public static final List<Site.Secret> SECRETS = List.of(
            new Site.Secret("needle_bridge", new BlockPos(29, 60, 74), Direction.WEST, Move.LEAP),
            new Site.Secret("needle_west", new BlockPos(-120, 60, -13), Direction.SOUTH, Move.LEAP),
            new Site.Secret("shaft_south", new BlockPos(-19, LOFT + 1, 89), Direction.NORTH, Move.WALL_KICK),
            new Site.Secret("shaft_castle", new BlockPos(29, LOFT + 1, 45), Direction.SOUTH, Move.WALL_KICK),
            new Site.Secret("lid_bridge", new BlockPos(11, 55, 109), Direction.NORTH, Move.SLAM),
            new Site.Secret("lid_dunes", new BlockPos(26, 59, -71), Direction.NORTH, Move.SLAM));

    private record Spot(String id, int x, int z, Direction facing, Site.Reach reach) {}

    private record Den(String id, int x, int face, int in) {}

    private static final List<Den> DENS = List.of(new Den("den_south", 17, 88, 1), new Den("den_castle", -36, 53, -1));

    /** On open ground. Nothing grows near them. */
    private static final List<Spot> SPOTS = List.of(
            new Spot("shrine", 48, 122, Direction.WEST, Site.Reach.PLAIN),
            new Spot("shore", 28, 130, Direction.EAST, Site.Reach.PLAIN),
            new Spot("stand", -26, 118, Direction.EAST, Site.Reach.PLAIN),
            new Spot("pegs", 76, 128, Direction.WEST, Site.Reach.PLAIN),
            new Spot("west_ring", -54, 2, Direction.EAST, Site.Reach.PLAIN),
            new Spot("east_ring", 56, -22, Direction.WEST, Site.Reach.PLAIN),
            new Spot("back_gate", -14, -58, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("under_bridge", 10, 72, Direction.WEST, Site.Reach.PLAIN),
            new Spot("south_west", -124, 112, Direction.EAST, Site.Reach.DETOUR),
            new Spot("south_east", 124, 112, Direction.WEST, Site.Reach.DETOUR),
            new Spot("canyon_west", -103, -2, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("canyon_east", 122, 0, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("dunes_west", -122, -134, Direction.EAST, Site.Reach.DETOUR),
            new Spot("dunes_north", -100, -140, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("dunes_east", 40, -110, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("rim_east", 144, 32, Direction.WEST, Site.Reach.DETOUR),
            new Spot("canyon_far_east", 144, -68, Direction.WEST, Site.Reach.DETOUR),
            new Spot("canyon_far_west", -142, -74, Direction.EAST, Site.Reach.DETOUR),
            new Spot("rim_west", -144, 48, Direction.EAST, Site.Reach.DETOUR),
            new Spot("canyon_floor_east", 86, 50, Direction.NORTH, Site.Reach.DETOUR),
            new Spot("south_corner", -74, 144, Direction.NORTH, Site.Reach.DETOUR),
            new Spot("west_door", -96, 64, Direction.EAST, Site.Reach.PLAIN),
            new Spot("canyon_foot_west", -126, 30, Direction.NORTH, Site.Reach.DETOUR),
            new Spot("dunes_corner", -122, -106, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("canyon_floor_west", -130, -42, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("behind_shrine", 84, 82, Direction.EAST, Site.Reach.PLAIN),
            new Spot("ring_wall_west", -76, 18, Direction.WEST, Site.Reach.DETOUR),
            new Spot("ring_wall_east", 76, 18, Direction.EAST, Site.Reach.DETOUR),
            new Spot("back_garden", -24, -102, Direction.WEST, Site.Reach.PLAIN),
            new Spot("dunes_top", 72, -110, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("canyon_end_east", 134, -42, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("canyon_bend", 50, 68, Direction.NORTH, Site.Reach.DETOUR),
            new Spot("south_door", -86, 118, Direction.WEST, Site.Reach.PLAIN),
            new Spot("canyon_shelf", 40, 92, Direction.WEST, Site.Reach.PLAIN));

    static boolean near(int x, int z) {
        return SPOTS.stream().anyMatch(s -> Math.abs(s.x - x) <= 3 && Math.abs(s.z - z) <= 3)
                || SECRETS.stream().anyMatch(s -> Math.abs(s.pos().getX() - x) <= 5 && Math.abs(s.pos().getZ() - z) <= 5);
    }

    /** Whether the canyon's wall must stay as it is here: how far it is to a secret is measured to the block, and a cave needs its roof. */
    static boolean guards(int x, int z) {
        return SECRETS.stream().anyMatch(s -> Math.hypot(s.pos().getX() - x, s.pos().getZ() - z) <= (s.move() == Move.LEAP ? 25 : 13)) || DENS.stream().anyMatch(d -> Math.hypot(d.x - x, d.face + 5 * d.in - z) <= 13);
    }

    static void build(Site site, Land land) {
        Sculpt s = site.sculpt;
        for (Spot spot : SPOTS) {
            int feet = land.top(spot.x, spot.z) + 1;
            Halls.chestFront(s, spot.x, feet, spot.z, spot.facing);
            site.lootChest(spot.id, spot.x, feet, spot.z, spot.facing, spot.reach);
        }
        // Two caves at the foot of the canyon's walls, each beside a curtain of falling sand.
        for (Den den : DENS) den(site, den.id, den.x, den.face, den.in);

        needle(s, 29, 74, 59);
        needle(s, -120, -13, 59);
        shaft(s, -20, 85, 1);
        shaft(s, 28, 49, -1);
        lid(site, "lid_bridge", 11, 106, 60);
        lid(site, "lid_dunes", 26, -74, 64);
        site.secrets.addAll(SECRETS);
        // Quiet corners for a lost Subagent (docs/SUBAGENTS.md §4).
        site.lost("beach_west", -97, 61, 116, -106, 61, 103).lost("beach_east", 104, 61, 111, 119, 61, 104).lost("dunes", -122, 64, -125, -108, 64, -125).lost("canyon", 49, 28, 63, 34, 28, 58).lost("ridge", -114, 67, 60, -127, 67, 63);
    }

    /** A room at the end of a short way in, straight into the wall. {@code face} is where the wall starts, {@code in} which way it goes. */
    private static void den(Site site, String id, int x, int face, int in) {
        Sculpt s = site.sculpt;
        for (int d = -3; d <= 4; d++) s.clear(x, FLOOR + 1, face + d * in, x + 1, FLOOR + 3, face + d * in);
        s.carve(Sdf.ellipsoid(x + 1, FLOOR + 1, face + 7.5 * in, 4.2, 4.4, 3.6));
        for (int dx = -3; dx <= 4; dx++) for (int d = -2; d <= 11; d++) {
            int z = face + d * in;
            if (!s.v.isAir(x + dx, FLOOR + 1, z) || Math.hypot(dx - 0.5, d - 7.5) > 4.5 && (dx < 0 || dx > 1 || d > 5)) continue;
            s.box(x + dx, FLOOR - 1, z, x + dx, FLOOR, z, Beach.SOIL);
        }
        s.set(x + 3, FLOOR + 1, face + 7 * in, Blocks.LANTERN);
        site.lootChest(id, x, FLOOR + 1, face + 8 * in, in > 0 ? Direction.NORTH : Direction.SOUTH, Site.Reach.HIDDEN);
    }

    /** A tower of harder rock that was left standing, as high as the rim and too far from it to jump. */
    private static void needle(Sculpt s, int x, int z, int top) {
        s.fill(Sdf.lathe(x + 0.5, z + 0.5, 7, Sandbox.CANYON - 3, top, h -> {
            double up = (h - Sandbox.CANYON) / (top - Sandbox.CANYON);
            return up > 0.86 ? 3.1 : 2.2 + 3.2 * Math.pow(1 - Math.min(1, Math.max(0, up)), 2.2) + Math.sin(h * 0.9) * 0.35;
        }), Beach.ROCK);
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 2.7, top, top), Beach.SAND);
        for (int side = -1; side <= 1; side += 2) s.set(x + side * 2, top + 1, z, Blocks.LANTERN);
    }

    /** A crack two wide from the canyon's floor up to a room with a window, so its chest is seen from below. */
    private static void shaft(Sculpt s, int x, int face, int in) {
        for (int d = -8; d <= 6; d++) {
            s.clear(x, FLOOR + 1, face + d * in, x + 1, FLOOR + 3, face + d * in);
            if (d > -3) s.box(x, FLOOR, face + d * in, x + 1, FLOOR, face + d * in, Beach.SOIL);
        }
        // Whole walls to kick from, whatever the cliff does here.
        for (int d = 4; d <= 7; d++) for (int y = FLOOR + 1; y <= LOFT; y++) for (int side : new int[] {-1, 2}) s.set(x + side, y, face + d * in, Beach.ROCK);
        s.box(x, FLOOR + 4, face + 4 * in, x + 1, LOFT, face + 4 * in, Beach.ROCK);
        s.box(x, FLOOR + 1, face + 7 * in, x + 1, LOFT + 4, face + 7 * in, Beach.ROCK);
        s.clear(x, FLOOR + 1, face + 5 * in, x + 1, LOFT + 4, face + 6 * in);
        // The room, closed on all sides, and its window over the canyon.
        for (int d = 0; d <= 7; d++) s.box(x - 2, d < 5 ? LOFT : LOFT + 1, face + d * in, x + 3, LOFT + 4, face + d * in, Beach.ROCK);
        s.clear(x, LOFT + 1, face + 5 * in, x + 1, LOFT + 3, face + 5 * in);
        for (int d = 1; d <= 6; d++) s.clear(x - 1, LOFT + 1, face + d * in, x + 2, LOFT + 3, face + d * in);
        for (int d = 1; d <= 4; d++) s.box(x - 1, LOFT, face + d * in, x + 2, LOFT, face + d * in, Beach.SOIL);
        for (int d = -8; d <= 0; d++) s.clear(x, LOFT + 1, face + d * in, x + 1, LOFT + 2, face + d * in);
        // Barred, or whoever drops off the rim lands on the sill and walks in.
        s.box(x, LOFT + 1, face, x + 1, LOFT + 2, face, Blocks.IRON_BARS);
        s.set(x, LOFT + 1, face + 2 * in, Blocks.LANTERN);
    }

    /** A cracked lid in the ground with a cellar under it, and a ladder out. */
    private static void lid(Site site, String id, int x, int z, int ground) {
        Sculpt s = site.sculpt;
        int floor = ground - 6;
        s.box(x - 3, floor - 1, z - 3, x + 3, ground - 1, z + 6, Beach.SOIL);
        s.clear(x - 2, floor + 1, z - 1, x + 2, floor + 4, z + 5);
        s.clear(x - 1, floor + 5, z - 1, x + 1, ground, z + 1);
        for (int y = floor + 1; y < ground; y++) s.set(x, y, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        s.box(x - 2, ground, z - 2, x + 2, ground, z + 2, Blocks.CUT_SANDSTONE);
        s.box(x - 1, ground, z - 1, x + 1, ground, z + 1, Blocks.CHISELED_RED_SANDSTONE);
        // Light comes up through the crack in the middle.
        s.set(x, ground, z, Blocks.WAXED_COPPER_GRATE);
        site.lid(id, x - 1, ground, z - 1, x + 1, ground, z + 1);
        for (int side = -2; side <= 2; side += 4) s.set(x + side, floor + 1, z + 5, Blocks.LANTERN);
        // Up the ladder. The checks don't take one by themselves.
        site.route(x, floor + 1, z, x, ground + 1, z - 2);
    }
}
