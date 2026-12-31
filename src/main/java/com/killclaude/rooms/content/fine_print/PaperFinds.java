package com.killclaude.rooms.content.fine_print;

import com.killclaude.combat.Move;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;

/** What there is to find in The Fine Print: chest spots, and the six secrets that each take a move (docs/ROOMS_AND_PUZZLES.md §2d). */
final class PaperFinds {
    private PaperFinds() {}

    /** On a cloud, 17 from the edge of the sheets it can be reached from. */
    private static final int CLOUD_X = 118, CLOUD_Z = -46, MOON_X = -25, MOON_Z = -100;

    /** A crack in the side of a stack: x and z of its first column, the way in, the ground outside and the floor of its room. */
    private record Shaft(String id, int x, int z, Direction in, int ground, int loft) {
        BlockPos chest() {
            return new BlockPos(x, loft + 1, z).relative(in, 2).relative(in.getClockWise(), 0);
        }
    }

    private static final List<Shaft> SHAFTS = List.of(new Shaft("crack_south", 130, -65, Direction.NORTH, 67, 78), new Shaft("crack_west", 68, -76, Direction.EAST, 68, 78));

    private record Lid(String id, int x, int z) {}

    private static final List<Lid> LIDS = List.of(new Lid("lid_shop", -50, 40), new Lid("lid_biscuits", -52, 112));

    private record Spot(String id, int x, int z, Direction facing, Site.Reach reach) {}

    /** On open ground. Nothing grows near them. */
    private static final List<Spot> SPOTS = List.of(
            new Spot("bookmark_east", 14, 112, Direction.WEST, Site.Reach.PLAIN),
            new Spot("bookmark_west", -13, 110, Direction.EAST, Site.Reach.PLAIN),
            new Spot("chess_south", 40, 118, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("chess_east", 58, 102, Direction.WEST, Site.Reach.PLAIN),
            new Spot("chess_north", 48, 79, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("tea", -26, 116, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("tea_north", -20, 84, Direction.EAST, Site.Reach.PLAIN),
            new Spot("shop", -44, 74, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("reroll", -36, 38, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("footnote", 34, 82, Direction.WEST, Site.Reach.PLAIN),
            new Spot("mountain", 58, 34, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("east_way", 74, 66, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("east_door", 100, 90, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("south_east", 108, 114, Direction.WEST, Site.Reach.DETOUR),
            new Spot("curl", 118, 50, Direction.WEST, Site.Reach.DETOUR),
            new Spot("dragon_south", 88, 42, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("dragon_east", 131, 6, Direction.WEST, Site.Reach.DETOUR),
            new Spot("dragon_north", 84, -36, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("north_east", 134, -40, Direction.WEST, Site.Reach.DETOUR),
            new Spot("sheets_east", 128, -76, Direction.WEST, Site.Reach.PLAIN),
            new Spot("sheets_corner", 128, -104, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("sheets_west", 78, -74, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("sheets_middle", 6, -106, Direction.EAST, Site.Reach.DETOUR),
            new Spot("behind_castle", 22, -64, Direction.SOUTH, Site.Reach.PLAIN),
            new Spot("behind_west", -26, -62, Direction.EAST, Site.Reach.PLAIN),
            new Spot("north_edge", -46, -104, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("river_east", -44, -34, Direction.WEST, Site.Reach.PLAIN),
            new Spot("wood_south", -84, 6, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("wood_west", -132, -30, Direction.EAST, Site.Reach.DETOUR),
            new Spot("wood_corner", -132, 6, Direction.EAST, Site.Reach.DETOUR),
            new Spot("inkwell", -132, -76, Direction.EAST, Site.Reach.DETOUR),
            new Spot("hollow", -90, 74, Direction.NORTH, Site.Reach.PLAIN),
            new Spot("hollow_step", -70, 28, Direction.SOUTH, Site.Reach.DETOUR),
            new Spot("hollow_west", -132, 60, Direction.NORTH, Site.Reach.DETOUR),
            new Spot("south_west", -130, 110, Direction.EAST, Site.Reach.DETOUR),
            new Spot("south_rim", -92, 112, Direction.NORTH, Site.Reach.DETOUR));

    /** Quiet corners for a lost Subagent: x and z of its feet, and of its letterbox. */
    private static final int[][] LOST = {{-112, 104, -122, 112}, {120, 98, 128, 90}, {-34, -78, -44, -72}, {126, 34, 130, 22}, {-128, 34, -132, 24}};

    static boolean near(int x, int z) {
        if (QuestPlaces.near(x, z)) return true;
        for (Spot spot : SPOTS) if (Math.abs(spot.x - x) <= 5 && Math.abs(spot.z - z) <= 5) return true;
        for (int[] at : LOST) if (Math.abs(at[0] - x) <= 5 && Math.abs(at[1] - z) <= 5 || Math.abs(at[2] - x) <= 5 && Math.abs(at[3] - z) <= 5) return true;
        for (Lid lid : LIDS) if (Math.abs(lid.x - x) <= 7 && Math.abs(lid.z - z) <= 9) return true;
        for (Shaft shaft : SHAFTS) if (Math.hypot(shaft.x - x, shaft.z - z) <= 13) return true;
        return Math.hypot(x - CLOUD_X, z - CLOUD_Z) < 22 || Math.hypot(x - MOON_X, z - MOON_Z) < 22;
    }

    static void build(Site site, Sculpt s, Land land) {
        for (Spot spot : SPOTS) {
            int y = land.top(spot.x, spot.z);
            flat(s, spot.x, y, spot.z, 2);
            Halls.chestFront(s, spot.x, y + 1, spot.z, spot.facing);
            site.lootChest(spot.id, spot.x, y + 1, spot.z, spot.facing, spot.reach);
        }
        String[] ids = {"south_west", "south_east", "north", "east_rim", "west_rim"};
        for (int i = 0; i < LOST.length; i++) {
            int[] at = LOST[i];
            int y0 = land.top(at[0], at[1]), y1 = land.top(at[2], at[3]);
            flat(s, at[0], y0, at[1], 3);
            flat(s, at[2], y1, at[3], 1);
            site.lost(ids[i], at[0], y0 + 1, at[1], at[2], y1 + 1, at[3]);
        }
        cloud(s, CLOUD_X, CLOUD_Z, FinePrint.HIGH);
        site.secret("cloud", CLOUD_X, FinePrint.HIGH + 1, CLOUD_Z, Direction.NORTH, Move.LEAP);
        moon(s, MOON_X, MOON_Z, FinePrint.SHEETS);
        site.secret("moon", MOON_X, FinePrint.SHEETS + 1, MOON_Z, Direction.EAST, Move.LEAP);
        for (Shaft shaft : SHAFTS) shaft(site, s, shaft);
        for (Lid lid : LIDS) lid(site, s, lid, land.top(lid.x, lid.z));
    }

    /** Level ground with nothing on it, on the page as it is. */
    private static void flat(Sculpt s, int x, int y, int z, int r) {
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            for (int h = y; h > y - 4 && s.v.isAir(x + dx, h, z + dz); h--) s.set(x + dx, h, z + dz, PaperBlocks.PAGE.get());
            if (!s.v.isFull(x + dx, y, z + dz)) s.set(x + dx, y, z + dz, PaperBlocks.PAGE.get());
            s.clear(x + dx, y + 1, z + dz, x + dx, y + 3, z + dz);
        }
    }

    // ---- Leap ----------------------------------------------------------------------------------------------

    /** A cloud of card on a stick, as high as the sheets and too far from them to jump. */
    private static void cloud(Sculpt s, int x, int z, int top) {
        stick(s, x, z, top - 4);
        for (int[] puff : new int[][] {{0, 0, 4}, {-5, -1, 3}, {5, -1, 3}, {-2, 1, 3}, {3, 1, 3}}) for (int dx = -puff[2]; dx <= puff[2]; dx++) for (int dy = -puff[2]; dy <= puff[2]; dy++) {
            double r = Math.hypot(dx, dy);
            if (r <= puff[2] + 0.3 && dy <= 0) s.box(x + puff[0] + dx, top + puff[1] + dy, z - 1, x + puff[0] + dx, top + puff[1] + dy, z + 1, r > puff[2] - 0.8 ? PaperBlocks.CARD_PALE.get() : Blocks.WHITE_CONCRETE);
        }
        s.box(x - 2, top, z - 3, x + 2, top, z + 3, PaperBlocks.CARD_PALE.get());
        s.box(x - 1, top, z - 2, x + 1, top, z + 2, PaperBlocks.CARD.get());
        s.clear(x - 7, top + 1, z - 3, x + 7, top + 5, z + 3);
    }

    /** The same with a crescent moon, lying on its back. */
    private static void moon(Sculpt s, int x, int z, int top) {
        stick(s, x, z, top - 6);
        for (int d = -8; d <= 8; d++) for (int h = -7; h <= 4; h++) {
            if (Math.hypot(d, h - 1) > 8 || Math.hypot(d, h - 5.5) < 8 || h > 0 && Math.abs(d) < 5) continue;
            s.box(x - 1, top + h, z + d, x + 1, top + h, z + d, Blocks.YELLOW_TERRACOTTA);
        }
        s.box(x - 3, top, z - 2, x + 3, top, z + 2, PaperBlocks.CARD_PALE.get());
        s.box(x - 2, top, z - 1, x + 2, top, z + 1, PaperBlocks.CARD.get());
        s.clear(x - 3, top + 1, z - 4, x + 3, top + 4, z + 4);
    }

    private static void stick(Sculpt s, int x, int z, int top) {
        for (int y = top; y > 40 && s.v.isAir(x, y, z); y--) s.set(x, y, z, PaperBlocks.cane(Direction.Axis.Y));
    }

    // ---- Wall Kick -------------------------------------------------------------------------------------------

    /** A crack two wide up through a stack, and a room at its top with a window over the ground, so its chest is seen from below. */
    private static void shaft(Site site, Sculpt s, Shaft at) {
        Direction in = at.in, side = in.getClockWise();
        int f = at.ground, top = at.loft + 4;
        Block3 put = (d, u, y, air) -> s.set(at.x + in.getStepX() * d + side.getStepX() * u, y, at.z + in.getStepZ() * d + side.getStepZ() * u, air ? Sculpt.AIR : Book.sheaf(y).defaultBlockState());
        // All of it in whole paper first: the sheets' edges are not straight.
        for (int d = 0; d <= 8; d++) for (int u = -3; u <= 4; u++) for (int y = f; y <= top; y++) put.at(d, u, y, false);
        for (int d = -7; d <= 6; d++) for (int u = 0; u <= 1; u++) {
            put.at(d, u, f, false);
            for (int y = f + 1; y <= f + 3; y++) put.at(d, u, y, true);
        }
        for (int d = 5; d <= 6; d++) for (int u = 0; u <= 1; u++) for (int y = f + 1; y <= at.loft + 3; y++) put.at(d, u, y, true);
        for (int d = 1; d <= 4; d++) for (int u = -2; u <= 3; u++) for (int y = at.loft + 1; y <= at.loft + 3; y++) put.at(d, u, y, true);
        // The window, barred, or whoever drops off the edge above walks in.
        for (int u = 0; u <= 1; u++) for (int y = at.loft + 1; y <= at.loft + 2; y++) s.set(at.x + side.getStepX() * u, y, at.z + side.getStepZ() * u, Blocks.IRON_BARS);
        BlockPos lamp = new BlockPos(at.x, at.loft + 1, at.z).relative(in, 1).relative(side, -2), chest = new BlockPos(at.x, at.loft + 1, at.z).relative(in, 2);
        s.set(lamp.getX(), lamp.getY(), lamp.getZ(), PaperBlocks.SHADE.get());
        site.secret(at.id, chest.getX(), chest.getY(), chest.getZ(), in, Move.WALL_KICK);
    }

    private interface Block3 {
        void at(int d, int u, int y, boolean air);
    }

    // ---- Slam ------------------------------------------------------------------------------------------------

    /** A place in the page that was cut round with a knife, with light under it. */
    private static void lid(Site site, Sculpt s, Lid at, int ground) {
        int x = at.x, z = at.z, floor = ground - 6;
        flat(s, x, ground, z, 3);
        s.box(x - 3, floor - 1, z - 3, x + 3, ground - 1, z + 6, PaperBlocks.CARD_PALE.get());
        s.clear(x - 2, floor + 1, z - 1, x + 2, floor + 4, z + 5);
        s.clear(x - 1, floor + 5, z - 1, x + 1, ground, z + 1);
        for (int y = floor + 1; y < ground; y++) s.set(x, y, z - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        s.box(x - 2, ground, z - 2, x + 2, ground, z + 2, PaperBlocks.CARD_PALE.get());
        s.box(x - 1, ground, z - 1, x + 1, ground, z + 1, PaperBlocks.CARD.get());
        s.set(x, ground, z, PaperBlocks.SHADE.get());
        site.lid(at.id, x - 1, ground, z - 1, x + 1, ground, z + 1);
        for (int side = -2; side <= 2; side += 4) s.set(x + side, floor + 1, z + 5, PaperBlocks.SHADE.get());
        site.secret(at.id, x, floor + 1, z + 3, Direction.NORTH, Move.SLAM);
        // Up the ladder. The checks don't take one by themselves.
        site.route(x, floor + 1, z, x, ground + 1, z - 2);
    }
}
