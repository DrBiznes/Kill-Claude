package com.killclaude.rooms.content.sandbox;

import com.killclaude.combat.Move;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.style.Canteen;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;

/** What there is to find in The Sandbox: chest spots, shrines, and the secrets that take a move (docs/ROOMS_AND_PUZZLES.md §2d). */
public final class Finds {
    private Finds() {}

    /** Ground of the canyon's floor at its walls, and of the rooms at the top of the two shafts. */
    private static final int FLOOR = Sandbox.CANYON + 1, LOFT = 41;

    /** Only one move gets you to each. Those under a lid hold no chest yet: nothing breaks a lid so far. */
    public static final List<Site.Secret> SECRETS = List.of(
            new Site.Secret("needle_bridge", new BlockPos(29, 60, 74), Direction.WEST, Move.LEAP),
            new Site.Secret("needle_west", new BlockPos(-120, 60, -13), Direction.SOUTH, Move.LEAP),
            new Site.Secret("shaft_south", new BlockPos(-19, LOFT + 1, 89), Direction.NORTH, Move.WALL_KICK),
            new Site.Secret("shaft_castle", new BlockPos(29, LOFT + 1, 45), Direction.SOUTH, Move.WALL_KICK),
            new Site.Secret("lid_bridge", new BlockPos(11, 55, 109), Direction.NORTH, Move.SLAM),
            new Site.Secret("lid_dunes", new BlockPos(26, 59, -71), Direction.NORTH, Move.SLAM));

    private record Spot(String id, int x, int z, Direction facing, Site.Reach reach) {}

    /** On open ground. Nothing grows near them. */
    private static final List<Spot> SPOTS = List.of(
            new Spot("shrine", 50, 122, Direction.WEST, Site.Reach.PLAIN),
            new Spot("shore", 28, 130, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("stand", -26, 118, Direction.EAST, Site.Reach.PLAIN),
            new Spot("pegs", 76, 128, Direction.WEST, Site.Reach.PLAIN),
            new Spot("west_ring", -54, 2, Direction.EAST, Site.Reach.PLAIN),
            new Spot("east_ring", 56, -22, Direction.WEST, Site.Reach.PLAIN),
            new Spot("back_gate", -14, -58, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("under_bridge", 10, 72, Direction.WEST, Site.Reach.PLAIN),
            new Spot("south_west", -124, 112, Direction.EAST, Site.Reach.DETOUR),
            new Spot("south_east", 124, 112, Direction.WEST, Site.Reach.DETOUR),
            new Spot("canyon_west", -104, -2, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("canyon_east", 122, 0, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("dunes_west", -118, -128, Direction.EAST, Site.Reach.DETOUR),
            new Spot("dunes_north", -50, -136, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("dunes_east", 66, -138, Direction.SOUTH, Site.Reach.DETOUR));

    static boolean near(int x, int z) {
        return SPOTS.stream().anyMatch(s -> Math.abs(s.x - x) <= 3 && Math.abs(s.z - z) <= 3)
                || SECRETS.stream().anyMatch(s -> Math.abs(s.pos().getX() - x) <= 5 && Math.abs(s.pos().getZ() - z) <= 5);
    }

    static void build(Site site, Land land) {
        Sculpt s = site.sculpt;
        for (Spot spot : SPOTS) site.lootChest(spot.id, spot.x, land.top(spot.x, spot.z) + 1, spot.z, spot.facing, spot.reach);
        for (Site.Secret secret : SECRETS) if (secret.move() != Move.SLAM) site.secrets.add(secret);
        // Two caves at the foot of the canyon's walls, each beside a curtain of falling sand.
        den(site, "den_south", 17, 88, 1);
        den(site, "den_castle", -36, 53, -1);

        needle(s, 29, 74, 59);
        needle(s, -120, -13, 59);
        shaft(s, -20, 85, 1);
        shaft(s, 28, 49, -1);
        lid(site, 11, 106, 60);
        lid(site, 26, -74, 64);

        Plot p = Sandbox.plot("mountain_shrine");
        site.mountainShrine("mountain", p.x(), p.y() + 1, p.z(), p.faces());
        p = Sandbox.plot("combat_shrine");
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.3;
            int x = p.x() + (int) Math.round(Math.cos(a) * 9), z = p.z() + (int) Math.round(Math.sin(a) * 9);
            spawns.add(i % 4 == 3 ? Site.air(x, p.y() + 6, z) : Site.ground(x, p.y() + 1, z));
        }
        site.combatShrine("combat", p.x(), p.y() + 1, p.z(), p.faces(), spawns);
    }

    /** What every main area has to offer. The food stand is a plain one until the shops are built. */
    static void services(Site site) {
        Sculpt s = site.sculpt;
        Plot p = Sandbox.plot("canteen");
        Canteen.build(site, s, p.x(), p.y() + 1, p.z(), p.faces(), Canteen.GARDEN);

        p = Sandbox.plot("big_chest");
        s.box(p.x() - 1, p.y() + 1, p.z() - 1, p.x() + 1, p.y() + 1, p.z() + 1, Beach.CROWN);
        site.bigChest = new BlockPos(p.x(), p.y() + 2, p.z());
        s.set(p.x(), p.y() + 2, p.z(), Sculpt.facing(Blocks.ENDER_CHEST, p.faces()));

        p = Sandbox.plot("reroll_shrine");
        s.set(p.x(), p.y() + 1, p.z(), Blocks.CHISELED_SANDSTONE);
        site.shrine = new BlockPos(p.x(), p.y() + 2, p.z());
        s.set(p.x(), p.y() + 2, p.z(), Halls.shrine());
        s.text(p.x() - 2, p.y() + 1, p.z() - 1, "killclaude.sign.shrine", 3);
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
    private static void lid(Site site, int x, int z, int ground) {
        Sculpt s = site.sculpt;
        int floor = ground - 6;
        s.box(x - 3, floor - 1, z - 3, x + 3, ground - 1, z + 6, Beach.SOIL);
        s.clear(x - 2, floor + 1, z - 1, x + 2, floor + 4, z + 5);
        s.clear(x - 1, floor + 5, z - 1, x + 1, ground, z + 1);
        for (int y = floor + 1; y < ground; y++) s.set(x, y, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        s.box(x - 2, ground, z - 2, x + 2, ground, z + 2, Blocks.CUT_SANDSTONE);
        s.box(x - 1, ground, z - 1, x + 1, ground, z + 1, Blocks.CHISELED_RED_SANDSTONE);
        for (int side = -2; side <= 2; side += 4) s.set(x + side, floor + 1, z + 5, Blocks.LANTERN);
        // Up the ladder. The checks don't take one by themselves.
        site.route(x, floor + 1, z, x, ground + 1, z - 2);
    }
}
