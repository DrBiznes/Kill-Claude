package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.lobby.LobbyStage;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Wilds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The landing (docs/HUB.md §2), which is the island's port. From the land to the sea: an arch of two masts, the square, a
 * timber quay where a party waits in a row (docs/LOBBY.md), and a jetty into the bay with Claude's first boat beside its
 * head. The kit stalls ({@link HubKits}) stand along the square's east side, and the quay runs on east to the post office's
 * harbour door.
 *
 * <p>The party's camera stands on the square and looks out to sea over the row. Between the two nothing may stand, and
 * what stands behind the row is that picture: look at the camera {@code lobby} after any change here.
 */
public final class HubLanding {
    private static final Plot PLOT = Homestead.plot("landing");
    private static final int G = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** The quay: its first and last row of planks, and how far it reaches to each side of the jetty. */
    private static final int QUAY = CZ + 6, EDGE = CZ + 9, WING = 13;
    /** The middle of the row, feet on the quay, a block and a half from its edge. */
    public static final Vec3 ROW = new Vec3(CX + 0.5, G + 1, EDGE - 0.5);
    /** The playground's way back, out of the camera's sight. */
    public static final BlockPos DEV_RETURN = new BlockPos(CX - 8, G + 2, CZ - 3);
    /** Where the jetty ends, and where its head begins. */
    static final int END = 118, HEAD = END - 5;
    /** The post office's harbour door, in the middle of its south wall. */
    private static final Plot POST = Homestead.plot("post_office");
    /** The bottom of the harbour. */
    private static final int BED = Homestead.SEA - 4;

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubLanding(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubLanding(site, before).make();
    }

    private void make() {
        square();
        arch();
        harbour();
        quay();
        jetty();
        boat();
        Lodge.lawn(s, PLOT);
        site.camera("landing", CX + 16, G + 12, CZ + 34, CX - 2, G + 3, CZ + 6).camera("landing_meet", ROW.x, ROW.y + 0.9, ROW.z - 9, ROW.x, ROW.y + 0.1, ROW.z).camera("landing_ship", CX + 1, G + 4, CZ + 22, CX - 12, G + 4, CZ + 30)
                .camera("landing_back", CX + 0.5, G + 7, CZ - 14, CX - 2, G + 4, CZ + 24).camera("port", CX - 30, G + 22, CZ + 40, CX + 14, G, CZ + 6).camera("port_quay", CX + 30, G + 9, CZ + 20, CX + 2, G + 1, CZ + 9);
        // What the party's screen shows in its smallest window (lobby.LobbyStage), without the party.
        Vec3 eye = ROW.add(0, LobbyStage.CAMERA_UP, -LobbyStage.CAMERA_BACK);
        double pitch = Math.toRadians(LobbyStage.pitch(LobbyStage.SMALLEST));
        site.camera("lobby", eye, eye.add(0, -Math.sin(pitch), Math.cos(pitch)), LobbyStage.CAMERA_FOV);
    }

    /** Stones, a bench, two lamps. The camera stands in its middle. */
    private void square() {
        Mix stones = Mix.patches(Blocks.STONE_BRICKS, 3, Blocks.COBBLESTONE, 2, Blocks.ANDESITE, 1, Blocks.STONE_BRICKS, 2, Blocks.MOSSY_COBBLESTONE, 1);
        for (int x = CX - 9; x <= CX + 9; x++) {
            for (int z = CZ - 9; z < QUAY; z++) {
                double d = Math.hypot(x - CX, z - CZ);
                if (d < 7.6) s.set(x, G, z, d > 6.6 ? Mix.of(Blocks.STONE_BRICKS) : stones);
            }
        }
        Lodge.path(s, CX + 0.5, CZ - 6, CX + 0.5, CZ - 11, G, 3.4);
        Lodge.path(s, CX - 6, CZ - 2, CX - 10, CZ - 5, G, 2);
        // The east side belongs to the kit stalls (HubKits).
        Lodge.bench(s, CX - 8, G + 1, CZ - 1, Direction.EAST);
        for (int side : new int[] {-1, 1}) Wilds.lamp(s, CX + side * 7, G + 1, CZ + 4);
        // For letters that are too early.
        s.set(CX - 7, G + 1, CZ - 5, Blocks.SPRUCE_FENCE);
        s.set(CX - 7, G + 2, CZ - 5, facing(Blocks.BARREL, Direction.SOUTH));
        String key = "killclaude.hub." + (before ? "before" : "after") + ".sign.";
        int z = CZ - 13, x = CX + 5;
        s.sign(x, s.top(x, z, G + 6, G - 2) + 1, z, Direction.SOUTH, key + "welcome", 4);
    }

    /** Two masts from ships that did not make it, and the yard of a third. */
    private void arch() {
        int z = CZ - 9, top = G + 9;
        for (int side : new int[] {-1, 1}) {
            int x = CX + side * 7;
            s.box(x - 1, G, z - 1, x + 1, G + 1, z + 1, Lodge.FOOT);
            s.box(x, G + 2, z, x, top + 2, z, Blocks.STRIPPED_SPRUCE_LOG);
            for (int y : new int[] {G + 4, top - 1}) for (Direction d : Direction.Plane.HORIZONTAL) s.set(x + d.getStepX(), y, z + d.getStepZ(), facing(Blocks.SPRUCE_TRAPDOOR, d).setValue(BlockStateProperties.OPEN, true));
            s.set(x, top + 3, z, Blocks.LANTERN);
            for (int k = 1; k <= 3; k++) s.set(x - side * k, top - 4 + k, z, k < 3 ? stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, true) : Blocks.SPRUCE_PLANKS.defaultBlockState());
        }
        for (int x = CX - 9; x <= CX + 9; x++) s.set(x, top, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        // Pennants, orange and cream. In the wrong version two of a kind hang side by side.
        for (int i = -4; i <= 4; i++) {
            Block wool = Math.floorMod(i + (before && i > 1 ? 1 : 0), 2) == 0 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL;
            s.set(CX + i, top + 1, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(CX + i, top - 1, z, wool);
            if (i % 2 == 0) s.set(CX + i, top - 2, z, facing(i % 4 == 0 ? Blocks.ORANGE_WALL_BANNER : Blocks.WHITE_WALL_BANNER, Direction.SOUTH));
        }
    }

    /** Open water right up to the quay, where a spit of sand lay: the sea has to show behind the party. */
    private void harbour() {
        for (int x = CX - 24; x <= POST.x() + 6; x++) {
            for (int z = EDGE + 1; z <= END + 12; z++) {
                // Round at both ends, so that it meets the beach in a curve.
                double out = x < CX - 16 ? (CX - 16 - x) / 8.0 : x > POST.x() - 4 ? (x - POST.x() + 4) / 10.0 : 0;
                if (z - EDGE < out * out * 9 + 1 && out > 0) continue;
                if (s.top(x, z, G + 6, BED) <= BED) continue;
                s.clear(x, Homestead.SEA + 1, z, x, G + 6, z);
                for (int y = BED + 1; y <= Homestead.SEA; y++) s.set(x, y, z, Blocks.WATER);
                s.set(x, BED, z, s.roll(x, BED, z, 2301) < 0.2 ? Blocks.GRAVEL : Blocks.SAND);
                if (s.roll(x, BED, z, 2302) < 0.12) s.set(x, BED + 1, z, Blocks.SEAGRASS);
            }
        }
    }

    /**
     * Planks along the water, with a wall of stone under their edge. The party stands on it: a square of copper for each of
     * them. East it goes on to the post office.
     */
    private void quay() {
        int east = POST.x() + 3;
        BlockState beam = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = CX - WING; x <= east; x++) {
            // Past the stalls it is a boardwalk, three planks wide.
            int from = x > CX + WING ? EDGE - 2 : QUAY;
            for (int z = from; z <= EDGE; z++) {
                s.clear(x, G + 1, z, x, G + 5, z);
                s.set(x, G, z, z == EDGE || z == from && Math.abs(x - CX) > 7 ? beam : Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        }
        for (int x = CX - 24; x <= east + 3; x++) {
            if (!s.v.at(x, Homestead.SEA, EDGE + 1).is(Blocks.WATER)) continue;
            for (int y = BED; y < G; y++) s.set(x, y, EDGE, y > Homestead.SEA ? Mix.of(Blocks.STONE_BRICKS) : Mix.patches(Blocks.STONE_BRICKS, 2, Blocks.MOSSY_STONE_BRICKS, 2, Blocks.COBBLESTONE, 1));
            // Where there are no planks, a kerb, so that nobody walks off the grass into the sea.
            if (x < CX - WING || x > east) {
                s.clear(x, G + 1, EDGE, x, G + 3, EDGE);
                s.set(x, G, EDGE, Blocks.STONE_BRICKS);
                s.set(x, G + 1, EDGE, Blocks.STONE_BRICK_WALL);
            }
        }
        // Where each of a party stands (LobbyStage.spot).
        for (int place = 0; place < LobbyStage.PLACES; place++) {
            int x = (int) Math.floor(ROW.x + ((LobbyStage.PLACES - 1) / 2.0 - place) * LobbyStage.SPACING);
            s.set(x, G, (int) Math.floor(ROW.z), before && place == 0 ? Blocks.GRAY_CONCRETE : Blocks.WAXED_CUT_COPPER);
        }
        // Bollards at the ends, out of the row's way, and what came off the last boat.
        for (int x : new int[] {CX - WING, CX - 8, CX + 8, CX + WING}) {
            s.set(x, G + 1, EDGE, Blocks.SPRUCE_LOG);
            s.set(x, G + 2, EDGE, x == CX - 8 || x == CX + 8 ? Blocks.LANTERN.defaultBlockState() : slab(Blocks.SPRUCE_SLAB, false));
        }
        Lodge.clutter(s, CX - 11, G + 1, EDGE - 1, Direction.NORTH);
        s.set(CX - 12, G + 1, QUAY + 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(CX + 11, G + 1, EDGE - 1, Blocks.COMPOSTER);
        s.set(CX + 12, G + 1, EDGE - 1, facing(Blocks.BARREL, Direction.NORTH));
        s.set(CX + 12, G + 2, EDGE - 1, Blocks.LANTERN);
        // The mail goes by sea too: a letterbox where the boardwalk begins, under the post office's colours.
        int box = CX + WING + 2;
        s.box(box, G + 1, EDGE, box, G + 4, EDGE, Blocks.SPRUCE_FENCE);
        s.set(box, G + 1, EDGE - 1, Blocks.SPRUCE_FENCE);
        s.set(box, G + 2, EDGE - 1, facing(Blocks.BARREL, Direction.NORTH));
        s.set(box, G + 5, EDGE, Blocks.WHITE_WOOL);
        s.set(box - 1, G + 5, EDGE, Blocks.ORANGE_WOOL);
        s.set(box + 1, G + 5, EDGE, Blocks.WHITE_WOOL);
        s.sign(box + 1, G + 1, EDGE - 1, Direction.NORTH, "killclaude.hub.sign.port_post", 4);
        for (int x = box + 4; x < east; x += 5) {
            s.set(x, G + 1, EDGE, Blocks.SPRUCE_LOG);
            s.set(x, G + 2, EDGE, (x - box) % 10 == 4 ? Blocks.LANTERN.defaultBlockState() : slab(Blocks.SPRUCE_SLAB, false));
        }
    }

    /** Three planks wide, so that there is water on both sides of it, and a head wide enough to sit and fish. */
    private void jetty() {
        for (int z = EDGE + 1; z <= END; z++) {
            boolean head = z >= HEAD;
            int half = head ? 6 : 1;
            for (int x = CX - half; x <= CX + half; x++) {
                boolean rim = head && (Math.abs(x - CX) == 6 || z == END);
                s.set(x, G, z, before && z == 103 && x > CX ? Blocks.GRAY_CONCRETE : rim ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
                s.clear(x, G + 1, z, x, G + 4, z);
            }
        }
        // Piles beside it. Along the stem they end at the planks, with a lamp on every other one, so that the party's
        // camera sees the water past them; at the head they stand up as posts.
        for (int z = EDGE + 3; z < HEAD - 1; z += 4) {
            int x = CX + ((z - EDGE) % 8 == 3 ? -2 : 2);
            for (int y = G; y > BED - 3 && !s.v.isFull(x, y, z); y--) s.set(x, y, z, Blocks.SPRUCE_LOG);
            s.set(x, G + 1, z, Blocks.LANTERN);
        }
        for (int z = HEAD; z <= END; z += 4) {
            for (int side : new int[] {-1, 1}) {
                int x = CX + side * 7;
                for (int y = G + 1; y > BED - 3 && !s.v.isFull(x, y, z); y--) s.set(x, y, z, Blocks.SPRUCE_LOG);
                s.set(x, G + 2, z, z == HEAD ? Blocks.LANTERN.defaultBlockState() : slab(Blocks.SPRUCE_SLAB, false));
            }
        }
        for (int z = HEAD; z <= END; z++) for (int x : new int[] {CX - 6, CX + 6}) if (!(x < CX && z < END - 1)) s.set(x, G + 1, z, Blocks.SPRUCE_FENCE);
        for (int x = CX - 5; x <= CX + 5; x++) if (Math.abs(x - CX) > 1) s.set(x, G + 1, END, Blocks.SPRUCE_FENCE);
        // A ladder for whoever fell in.
        for (int y = G; y >= Homestead.SEA - 1; y--) s.set(CX, y, END + 1, facing(Blocks.LADDER, Direction.SOUTH));
        Lodge.clutter(s, CX + 4, G + 1, END - 2, Direction.WEST);
        s.set(CX + 4, G + 1, END - 4, Blocks.CARTOGRAPHY_TABLE);
        Lodge.bench(s, CX, G + 1, END - 3, Direction.SOUTH);
    }

    /**
     * The boat he came with, the Context Window: small, round, one sail, and low in the water. The hull is a lathe along its
     * keel, cut off flat at the deck. It lies off the head's west side, stern to the land, where the party's camera has all
     * of it, sail and smile, beside whoever stands in the row.
     */
    private void boat() {
        double cx = CX - 11, cz = END + 2;
        int deck = G - 1, half = 7;
        for (int z = (int) cz - half; z <= cz + half; z++) {
            double t = (z - cz) / half, bow = Math.max(0, t), stern = Math.max(0, -t);
            double wide = 3.3 * Math.sqrt(Math.max(0, 1 - Math.pow(bow, 2.4))) * (1 - 0.3 * stern * stern);
            int rail = deck + 1 + (int) Math.round(bow * bow * 2 + stern * stern), keel = Homestead.SEA - 2 + (int) Math.round(bow * bow * 2 + stern * stern);
            for (int x = (int) (cx - 4); x <= cx + 4; x++) {
                for (int y = keel; y <= rail; y++) {
                    double up = Math.min(1, (y - keel + 1.2) / (deck - keel + 0.0)), w = wide * Math.pow(up, 0.45), d = Math.abs(x - cx);
                    if (d > w + 0.2) continue;
                    boolean skin = d > w - 0.8 || y == keel;
                    if (y == rail) {
                        if (skin) s.set(x, y, z, slab(Blocks.SPRUCE_SLAB, false));
                    } else if (skin) s.set(x, y, z, y == deck ? Blocks.STRIPPED_SPRUCE_WOOD : y < Homestead.SEA ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                    else if (y == deck - 1) s.set(x, y, z, Blocks.OAK_PLANKS);
                    else s.set(x, y, z, Sculpt.AIR);
                }
            }
        }
        int mx = (int) cx, mz = (int) cz, foot = deck;
        s.box(mx, foot - 1, mz, mx, foot + 9, mz, Blocks.SPRUCE_LOG);
        // A square sail full of the wind that brought him, on two yards, with the smile he puts on everything he likes. It
        // bellies towards the land, so the smile looks at whoever stands on the quay.
        int low = foot + 3, high = foot + 8;
        for (int y : new int[] {low - 1, high + 1}) s.box(mx - 4, y, mz - 1, mx + 4, y, mz - 1, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int x = mx - 3; x <= mx + 3; x++) {
            for (int y = low; y <= high; y++) {
                double u = (x - mx) / 3.6, v = (y - (low + high) / 2.0) / 3.1;
                int belly = (int) Math.round(1.6 * Math.max(0, 1 - u * u) * Math.max(0, 1 - v * v));
                boolean eye = Math.abs(x - mx) == 2 && y >= low + 3 && y <= low + 4, mouth = y == low + 1 && Math.abs(x - mx) <= 1 || y == low + 2 && Math.abs(x - mx) == 2;
                Block wool = eye || mouth ? Blocks.BROWN_WOOL : before && x == mx + 3 && y > low + 3 ? Blocks.LIGHT_GRAY_WOOL : y == low || y == high ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL;
                s.set(x, y, mz - 1 - belly, wool);
            }
        }
        for (int k = 1; k <= 3; k++) s.set(mx, foot + 9, mz - k, k < 3 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
        // On deck: a hatch, what he had with him, and a lamp at the stern.
        s.set(mx, deck, mz - 3, facing(Blocks.SPRUCE_TRAPDOOR, Direction.NORTH));
        s.set(mx + 1, deck, mz + 3, facing(Blocks.CHEST, Direction.WEST));
        s.set(mx - 1, deck, mz + 3, Blocks.CRAFTING_TABLE);
        s.set(mx - 1, deck, mz - 2, facing(Blocks.ORANGE_BED, Direction.NORTH).setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        s.set(mx - 1, deck, mz - 1, facing(Blocks.ORANGE_BED, Direction.NORTH).setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        s.set(mx, deck + 2, (int) cz - half, Blocks.LANTERN);
        // The way over from the jetty's head, one step down.
        int over = END - 2;
        for (int x = mx + 3; x <= CX - 7; x++) {
            s.set(x, deck, over, x == CX - 7 ? slab(Blocks.SPRUCE_SLAB, true) : slab(Blocks.SPRUCE_SLAB, false).setValue(BlockStateProperties.SLAB_TYPE, net.minecraft.world.level.block.state.properties.SlabType.DOUBLE));
            s.clear(x, deck + 1, over, x, deck + 3, over);
        }
        s.sign(CX - 6, G + 1, over - 1, Direction.EAST, "killclaude.hub.sign.ship", 4);
    }
}
