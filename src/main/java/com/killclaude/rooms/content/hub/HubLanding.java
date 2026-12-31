package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.harbour.HarbourStar;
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
 * The landing (docs/HUB.md §2), which is the island's port. From the land to the sea: the square, a timber quay where a party
 * waits in a row (docs/LOBBY.md), and a jetty into the bay with Claude's first boat off its head. Two breakwaters
 * ({@link HubBreakwaters}) curve round the bay and end in beacons.
 *
 * <p>The party's camera stands on the square and looks out to sea over the row. Between the two nothing may stand, and
 * what stands behind the row is that picture: look at the camera {@code lobby} after any change here.
 */
public final class HubLanding {
    private static final Plot PLOT = Homestead.plot("landing");
    private static final int G = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** The quay: its first and last row of planks, how far it reaches to each side, and how far of that lies before the arrival square. */
    private static final int QUAY = CZ + 6, EDGE = CZ + 9, REACH = 39, SQUARE = HarbourLand.HOUSE_HALF;
    /** The lowest row of the Context Window's sail. */
    private static final int SAIL = G + 3;
    /** The middle of the row, feet on the quay, a block and a half from its edge. */
    public static final Vec3 ROW = new Vec3(CX + 0.5, G + 1, EDGE - 0.5);
    /** The playground's way back, out of the camera's sight. */
    public static final BlockPos DEV_RETURN = new BlockPos(CX - 8, G + 2, CZ - 3);
    /** Where the jetty ends, and where its head begins. */
    static final int END = 118, HEAD = END - 5;
    /** The bottom of the harbour. */
    private static final int BED = HarbourLand.BED;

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
        quay();
        star();
        crane();
        jetty();
        // Before the boat: it clears the water beside its arms.
        HubBreakwaters.build(site, before);
        boat();
        site.camera("landing", CX + 16, G + 12, CZ + 34, CX - 2, G + 3, CZ + 6).camera("landing_meet", ROW.x, ROW.y + 0.9, ROW.z - 9, ROW.x, ROW.y + 0.1, ROW.z).camera("landing_ship", CX + 1, G + 6, CZ + 24, CX - 8, G + 5, CZ + 42).camera("boat_side", CX - 27, G + 6, CZ + 36, CX - 10, G + 3, CZ + 42)
                .camera("landing_back", CX + 0.5, G + 7, CZ - 14, CX - 2, G + 4, CZ + 24).camera("port", CX - 34, G + 24, CZ + 66, CX + 6, G, CZ + 14).camera("port_quay", CX + 36, G + 9, CZ + 26, CX + 2, G + 1, CZ + 12);
        // What the party's screen shows in its smallest window (lobby.LobbyStage), without the party.
        Vec3 eye = ROW.add(0, LobbyStage.CAMERA_UP, -LobbyStage.CAMERA_BACK);
        double pitch = Math.toRadians(LobbyStage.pitch(LobbyStage.SMALLEST));
        site.camera("lobby", eye, eye.add(0, -Math.sin(pitch), Math.cos(pitch)), LobbyStage.CAMERA_FOV);
    }

    /**
     * Planks along the water from one breakwater's root to the other, over a wall of stone. The party stands on it: a square of
     * copper for each of them. Beyond the arrival square it is a paved promenade.
     */
    private void quay() {
        BlockState coping = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = CX - REACH; x <= CX + REACH; x++) {
            int ax = Math.abs(x - CX);
            // North of the quay the square is the gatehouse's; past it the promenade is ours.
            for (int z = ax > SQUARE ? QUAY - 5 : QUAY; z <= EDGE; z++) {
                s.clear(x, G + 1, z, x, G + 6, z);
                if (z == EDGE) s.set(x, G, z, coping);
                else if (ax > SQUARE) s.set(x, G, z, Town.PAVING);
                else s.set(x, G, z, z == QUAY ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS);
                s.set(x, G - 1, z, Lodge.FOOT);
            }
        }
        // The wall under it: dressed stone above the water, darker and mossy below, a buttress every six blocks.
        for (int x = CX - REACH; x <= CX + REACH; x++) {
            if (!s.v.at(x, Homestead.SEA, EDGE + 1).is(Blocks.WATER)) continue;
            for (int y = BED; y < G; y++) s.set(x, y, EDGE, y > Homestead.SEA ? Mix.of(Blocks.STONE_BRICKS) : Mix.patches(Blocks.STONE_BRICKS, 2, Blocks.MOSSY_STONE_BRICKS, 2, Blocks.COBBLESTONE, 1));
            if (Math.floorMod(x - CX, 6) == 3 && Math.abs(x - CX) > 4) {
                for (int y = BED; y < G - 1; y++) s.set(x, y, EDGE + 1, Lodge.FOOT);
                s.set(x, G - 1, EDGE + 1, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false));
            }
        }
        // Where each of a party stands (LobbyStage.spot).
        for (int place = 0; place < LobbyStage.PLACES; place++) {
            int x = (int) Math.floor(ROW.x + ((LobbyStage.PLACES - 1) / 2.0 - place) * LobbyStage.SPACING);
            s.set(x, G, (int) Math.floor(ROW.z), before && place == 0 ? Blocks.GRAY_CONCRETE : Blocks.WAXED_CUT_COPPER);
        }
        // Bollards to tie up at, and lamps on the edge, all well out of the row's way.
        for (int side : new int[] {-1, 1}) {
            for (int far : new int[] {8, 14, 23, 29}) {
                s.set(CX + side * far, G + 1, EDGE, Town.TRIM);
                s.set(CX + side * far, G + 2, EDGE, far == 8 ? Blocks.LANTERN.defaultBlockState() : slab(Blocks.DARK_OAK_SLAB, false));
            }
            for (int far : new int[] {11, 19, 26, 33}) Town.lamp(s, CX + side * far, G + 1, EDGE, Direction.NORTH);
        }
        Lodge.clutter(s, CX - 12, G + 1, EDGE - 1, Direction.NORTH);
        Lodge.clutter(s, CX - 31, G + 1, QUAY - 3, Direction.EAST);
        s.set(CX + 12, G + 1, EDGE - 1, Blocks.COMPOSTER);
        s.set(CX + 13, G + 1, EDGE - 1, facing(Blocks.BARREL, Direction.NORTH));
        s.set(CX + 13, G + 2, EDGE - 1, Blocks.LANTERN);
        Lodge.bench(s, CX + 30, G + 1, QUAY - 4, Direction.SOUTH);
        Lodge.bench(s, CX - 30, G + 1, QUAY - 4, Direction.SOUTH);
        // The mail goes by sea too: a letterbox under the post's colours.
        int box = CX + 16;
        s.box(box, G + 1, EDGE, box, G + 4, EDGE, Blocks.DARK_OAK_FENCE);
        s.set(box, G + 1, EDGE - 1, Blocks.DARK_OAK_FENCE);
        s.set(box, G + 2, EDGE - 1, facing(Blocks.BARREL, Direction.NORTH));
        s.set(box, G + 5, EDGE, Blocks.WHITE_WOOL);
        s.set(box - 1, G + 5, EDGE, Blocks.ORANGE_WOOL);
        s.set(box + 1, G + 5, EDGE, Blocks.WHITE_WOOL);
        s.sign(box + 1, G + 1, EDGE - 1, Direction.NORTH, "killclaude.hub.sign.port_post", 4);
    }

    /**
     * A Harbour Star on a stone plinth at the quay's edge, within reach: press it and every star in the bay answers. East of
     * the row, well outside the party's picture.
     */
    private void star() {
        int x = CX + 10, z = EDGE - 1;
        s.set(x, G + 1, z, Blocks.CHISELED_STONE_BRICKS);
        HarbourStar.build(new BlockPos(x, G + 2, z), false, before, (at, state) -> s.set(at.getX(), at.getY(), at.getZ(), state));
        s.sign(x - 1, G + 1, z, Direction.NORTH, "killclaude.hub.sign." + (before ? "star_off" : "star"), 4);
        site.arrival("star", x + 0.5, G + 1, z - 2.5, 0);
        site.camera("star_quay", x - 2.5, G + 3.4, z - 5, x + 0.5, G + 2.6, z);
    }

    /** A crane on the east promenade, lifting a barrel out over the water. */
    private void crane() {
        int x = CX + 31, z = EDGE - 5;
        BlockState along = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx == 0 || dz == 0) s.set(x + dx, G + 1, z + dz, slab(Blocks.STONE_BRICK_SLAB, false));
        s.box(x, G + 1, z, x, G + 6, z, Blocks.STRIPPED_DARK_OAK_LOG);
        for (int dz = 1; dz <= 7; dz++) s.set(x, G + 6, z + dz, along);
        // A brace under the arm, and a short tail behind with a stone to weigh it down.
        s.set(x, G + 5, z + 1, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, true));
        s.set(x, G + 6, z - 1, along);
        s.set(x, G + 5, z - 1, Blocks.COBBLED_DEEPSLATE);
        s.set(x, G + 7, z, Blocks.LANTERN);
        for (int y = G + 3; y <= G + 5; y++) s.set(x, y, z + 7, Blocks.CHAIN);
        s.set(x, G + 2, z + 7, facing(Blocks.BARREL, Direction.UP));
        s.set(x - 1, G + 1, z + 1, facing(Blocks.BARREL, Direction.UP));
        s.set(x + 1, G + 1, z + 1, Blocks.HAY_BLOCK);
        site.camera("crane", x - 8, G + 5, z - 3, x, G + 4, z + 4);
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
        // The head's posts end at its planks and it has no rail: from the party's camera the sea shows over it.
        for (int z = HEAD; z <= END; z += 4) {
            // Only on the east: on the west they would stand in front of the boat.
            for (int y = G; y > BED - 3 && !s.v.isFull(CX + 7, y, z); y--) s.set(CX + 7, y, z, Blocks.SPRUCE_LOG);
        }
        // A ladder for whoever fell in.
        for (int y = G; y >= Homestead.SEA - 1; y--) s.set(CX, y, END + 1, facing(Blocks.LADDER, Direction.SOUTH));
    }

    /**
     * The boat he came with, the Context Window: small, round, one mast, and low in the water, with a sail far too big for her.
     * The hull is a lathe along its keel, cut off flat at the deck. She lies stern to the land off the head's west side, inside
     * the mouth: from the party's camera all of her shows, with sky above, between the jetty and the west beacon.
     */
    private void boat() {
        double cx = CX - 10, cz = END + 8;
        int deck = G - 1, half = 5;
        for (int z = (int) cz - half; z <= cz + half; z++) {
            double t = (z - cz) / half, bow = Math.max(0, t), stern = Math.max(0, -t);
            double wide = 2.4 * Math.sqrt(Math.max(0, 1 - Math.pow(bow, 2.4))) * (1 - 0.3 * stern * stern);
            int rail = deck + 1 + (int) Math.round(bow * bow * 2 + stern * stern), keel = Homestead.SEA - 2 + (int) Math.round(bow * bow * 2 + stern * stern);
            for (int x = (int) (cx - 3); x <= cx + 3; x++) {
                for (int y = keel; y <= rail; y++) {
                    double up = Math.min(1, (y - keel + 1.2) / (deck - keel + 0.0)), w = wide * Math.pow(up, 0.45), d = Math.abs(x - cx);
                    if (d > w + 0.2) continue;
                    boolean skin = d > w - 0.8 || y == keel;
                    if (y == rail) {
                        if (skin) s.set(x, y, z, slab(Blocks.DARK_OAK_SLAB, false));
                    } else if (skin) s.set(x, y, z, y == deck ? Blocks.ORANGE_TERRACOTTA : y < Homestead.SEA ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                    else if (y == deck - 1) s.set(x, y, z, Blocks.OAK_PLANKS);
                    else s.set(x, y, z, Sculpt.AIR);
                }
            }
        }
        int mx = (int) cx, mz = (int) cz;
        s.box(mx, deck - 1, mz, mx, SAIL + 6, mz, Blocks.STRIPPED_DARK_OAK_LOG);
        sail(mx, mz - 1);
        // His colours over it all.
        s.set(mx, SAIL + 7, mz, Blocks.ORANGE_WOOL);
        // On deck: what he had with him, and a lamp at the stern.
        s.set(mx, deck, mz + 2, facing(Blocks.CHEST, Direction.NORTH));
        s.set(mx, deck + 2, mz - half, Blocks.LANTERN);
        // The way over from the jetty's head, one step down: a plank along the water.
        for (int z = END; z <= mz - 2; z++) {
            s.clear(CX - 7, G, z, CX - 7, G + 2, z);
            s.set(CX - 7, deck, z, Blocks.SPRUCE_PLANKS);
        }
        s.sign(CX - 6, G + 1, END - 1, Direction.EAST, "killclaude.hub.sign.ship", 4);
    }

    /**
     * A square sail seven wide and six high, its foot over the height of the party's camera, so that all of it stands over the
     * horizon: two eyes and a smile in black on white, and an orange hem. Flat, so that the face reads from far off.
     */
    private void sail(int mx, int z) {
        String[] face = {
                "ooooooo",
                "..#.#..",
                "..#.#..",
                ".#...#.",
                "..###..",
                "ooooooo"};
        BlockState yard = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int y : new int[] {SAIL - 1, SAIL + face.length}) s.box(mx - 3, y, z, mx + 3, y, z, yard);
        for (int row = 0; row < face.length; row++) {
            int y = SAIL + face.length - 1 - row;
            for (int dx = -3; dx <= 3; dx++) {
                // The picture's left is the east, +x.
                char c = face[row].charAt(3 - dx);
                Block wool = c == '#' ? Blocks.BLACK_WOOL : c == 'o' ? Blocks.ORANGE_WOOL : before && dx == 3 && row == 1 ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL;
                s.set(mx + dx, y, z, wool);
            }
        }
    }
}
