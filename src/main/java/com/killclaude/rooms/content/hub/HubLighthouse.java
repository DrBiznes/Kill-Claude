package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Wilds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The lighthouse (docs/HUB.md §2): stats. The keeper has his hall at its foot, where the big numbers stand on plinths; the
 * stair inside the tower leads up to a gallery from which you see the whole island.
 *
 * <p>In the wrong version one stripe is a block thicker than the others.
 */
public final class HubLighthouse {
    private static final Plot PLOT = Homestead.plot("lighthouse");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int TX = CX + 3, TZ = CZ, TOP = F + 28;
    private static final int X0 = CX - 13, X1 = CX - 1, Z0 = CZ - 4, Z1 = CZ + 4, EAVE = F + 6;

    /** The middle of the lamp. At night its beam goes round from here ({@code client/sky/HubNight}). */
    public static final Vec3 LAMP = new Vec3(TX + 0.5, TOP + 8, TZ + 0.5);
    /** The keeper's open book. The log itself is read by asking him ({@code world/hub/keepsakes/client/LogScreen}). */
    public static final BlockPos LOG = new BlockPos(X0 + 2, F + 1, Z1 - 2);
    /** The shelves, one row over the other. Each player sees a book in them for every run they finished. */
    public static final List<BlockPos> BOOKS = books();

    private static List<BlockPos> books() {
        List<BlockPos> out = new ArrayList<>();
        for (int y = F + 1; y <= F + 3; y++) for (int z = CZ - 1; z <= CZ + 1; z++) out.add(new BlockPos(X0 + 1, y, z));
        return List.copyOf(out);
    }

    /**
     * A big number on a plinth.
     *
     * @param id    which one it is ({@code world/hub/keepsakes/client/LogBook})
     * @param faces the way into the room
     */
    public record Exhibit(String id, BlockPos plinth, Direction faces) {}

    public static final List<Exhibit> EXHIBITS = List.of(
            new Exhibit("wins", new BlockPos(CX - 10, F + 1, Z0 + 1), Direction.SOUTH),
            new Exhibit("time", new BlockPos(CX - 8, F + 1, Z0 + 1), Direction.SOUTH),
            new Exhibit("kills", new BlockPos(CX - 10, F + 1, Z1 - 1), Direction.NORTH),
            new Exhibit("fastest", new BlockPos(CX - 7, F + 1, Z1 - 1), Direction.NORTH));
    /** Under the beam, from the books on: a lamp is lit here for each run that was won, as far as they go. */
    public static final List<BlockPos> WIN_LAMPS = java.util.stream.IntStream.range(0, 9).mapToObj(i -> new BlockPos(X0 + 2 + i, F + 4, CZ)).toList();

    private HubLighthouse() {}

    private static double radius(int y) {
        return 5.3 - 1.5 * (y - F) / (TOP - F);
    }

    static void build(Site site, Land land, boolean before) {
        Sculpt s = site.sculpt;
        Lodge.house(s, F, List.of(Lodge.wing(X0, Z0, X1, Z1, EAVE, true)), Mix.of(Blocks.WHITE_TERRACOTTA), Lodge.BOARDS, Lodge.SPRUCE);
        tower(s, before);
        lamp(s);
        Lodge.doorway(s, CX - 5, F, Z0, Direction.NORTH, 0, 3);
        // From the cottage into the tower.
        s.clear(X1 - 1, F + 1, TZ, TX - 3, F + 3, TZ);
        for (int x = X1 - 1; x <= TX - 3; x++) s.set(x, F, TZ, Blocks.SPRUCE_PLANKS);
        s.set(X1 - 1, F + 4, TZ, Lodge.HANGING);
        room(s);
        s.wallSign(CX - 7, F + 3, Z0 - 1, Direction.NORTH, "killclaude.hub.lighthouse.sign", 4);
        Lodge.path(s, CX - 4.5, Z0 - 1.5, CX - 1.5, CZ - PLOT.radius() - 1, F, 1.6);
        Lodge.lawn(s, PLOT, (x, z) -> z < Z0 && Math.abs(x - CX + 3) < 4);
        corbels(s);
        for (int[] at : new int[][] {{CX - 7, CZ - 6}, {CX - 2, CZ - 9}}) lantern(s, land, at[0], at[1]);
        headland(s, land);
        landing(site, land);
        site.labels.put("lighthouse_keeper", Site.mid(X0 + 5, F + 1, CZ));
        site.arrival("lighthouse", CX - 4.5, F + 1, Z0 - 2.5, 0).arrival("lighthouse_top", TX + 0.5, TOP + 1, TZ - 4.5, 135);
        site.camera("lh_above", CX, F + 58, CZ + 0.5, CX, F, CZ).camera("lh_sea", CX + 10, F + 12, CZ + 34, CX, F + 6, CZ).camera("lh_out", CX - 30, F + 12, CZ - 14, CX + 2, F + 15, CZ).camera("lh_near", CX - 12, F + 4, CZ - 14, CX, F + 7, CZ).camera("lh_far", 30, 118, 96, TX, F + 14, TZ)
                .camera("lh_in", CX - 2.5, F + 3, CZ - 1.5, X0 + 1, F + 2, CZ + 1).camera("lh_hall", CX - 3, F + 3.4, CZ, X0 + 1, F + 2, CZ).camera("lh_stairs", TX - 2.5, F + 2.7, TZ + 0.5, TX + 2, F + 5, TZ - 2).camera("lh_gallery", TX - 4.5, TOP + 2.7, TZ - 1, -10, 125, -30).camera("lh_top", TX - 10, TOP + 8, TZ - 9, TX, TOP + 2, TZ).camera("lh_landing", CX + 14, Homestead.SEA + 10, PIER_END + 10, CX - 2, Homestead.SEA + 4, PIER_END - 10)
                .camera("lh_walk", CX + 2, F + 3, CZ + 9, CX, Homestead.SEA + 1, PIER_END);
    }

    /** The captain's landing: the x of its middle, where its boards begin and where they end. */
    private static final int PIER = CX, PIER_START = CZ + 23, PIER_END = CZ + 36;

    /** A ring of upside-down stairs, so that the gallery sits on the tower and does not just stick out of it. */
    private static void corbels(Sculpt s) {
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= radius(TOP - 1) || d > radius(TOP - 1) + 1.1) continue;
            Direction out = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? Direction.EAST : Direction.WEST : dz > 0 ? Direction.SOUTH : Direction.NORTH;
            s.set(TX + dx, TOP - 1, TZ + dz, stairs(Blocks.STONE_BRICK_STAIRS, out.getOpposite(), true));
        }
    }

    private static void lantern(Sculpt s, Land land, int x, int z) {
        int y = land.top(x, z) + 1;
        s.set(x, y, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + 1, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + 2, z, Blocks.LANTERN);
    }

    /** Rocks where the sea meets the island, on the sides that face out. */
    private static void headland(Sculpt s, Land land) {
        for (int i = 0; i < 34; i++) {
            // From the east round to the south-west, a ray at a time, out to the first water.
            double a = -0.5 + i * 0.09 + s.roll(i, 0, 0, 961) * 0.05;
            for (int r = 8; r < 34; r++) {
                int x = (int) Math.round(CX + r * Math.cos(a)), z = (int) Math.round(CZ + r * Math.sin(a));
                int y = land.top(x, z);
                if (y != Land.NONE && land.water(x, z) == Land.NONE && y > Homestead.SEA) continue;
                if (Math.abs(x - PIER) > 5) Wilds.boulder(s, x, Homestead.SEA, z, 1.3 + s.roll(i, 1, 0, 962) * 1.6);
                break;
            }
        }
    }

    /**
     * Where the keeper's ship is to put in: a path down from the back of the tower, boards out over the water, two lamps at the
     * end and a berth that nothing has ever lain in. A bench half way, facing the sea.
     */
    private static void landing(Site site, Land land) {
        Sculpt s = site.sculpt;
        for (int z = CZ + 7; z < PIER_START; z++) {
            for (int x = PIER - 1; x <= PIER + 1; x++) {
                int y = land.top(x, z);
                if (y == Land.NONE || y <= Homestead.SEA) continue;
                s.clear(x, y + 1, z, x, y + 3, z);
                s.set(x, y, z, s.roll(x, y, z, 963) < 0.7 ? Wilds.PATH : Wilds.PATH_EDGE);
            }
        }
        for (int z : new int[] {CZ + 11, CZ + 19}) lantern(s, land, PIER + 2, z);
        int seat = land.top(PIER - 4, CZ + 13) + 1;
        for (int x = PIER - 6; x <= PIER - 2; x++) {
            s.set(x, seat - 1, CZ + 13, Blocks.SPRUCE_PLANKS);
            s.clear(x, seat, CZ + 13, x, seat + 2, CZ + 13);
        }
        Lodge.bench(s, PIER - 4, seat, CZ + 13, Direction.SOUTH);
        int deck = Homestead.SEA + 1;
        for (int z = PIER_START; z <= PIER_END; z++) {
            for (int x = PIER - 1; x <= PIER + 1; x++) {
                s.clear(x, deck + 1, z, x, deck + 3, z);
                s.set(x, deck, z, Blocks.SPRUCE_PLANKS);
            }
            if ((z - PIER_START) % 4 != 1) continue;
            for (int x : new int[] {PIER - 2, PIER + 2}) {
                for (int y = deck; y > Homestead.SEA - 12 && (y == deck || s.v.isOpen(x, y, z)); y--) s.set(x, y, z, Lodge.POST);
                s.set(x, deck + 1, z, Blocks.SPRUCE_FENCE);
            }
        }
        for (int x : new int[] {PIER - 2, PIER + 2}) {
            for (int y = deck; y > Homestead.SEA - 12 && (y == deck || s.v.isOpen(x, y, PIER_END)); y--) s.set(x, y, PIER_END, Lodge.POST);
            s.box(x, deck + 1, PIER_END, x, deck + 2, PIER_END, Blocks.SPRUCE_FENCE);
            s.set(x, deck + 3, PIER_END, Blocks.LANTERN);
        }
        s.set(PIER + 1, deck + 1, PIER_END - 3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.sign(PIER - 1, deck + 1, PIER_END - 1, Direction.NORTH, "killclaude.hub.lighthouse.berth", 4);
        site.camera("lh_berth", PIER + 0.5, deck + 2.6, PIER_START - 3, PIER + 0.5, deck + 1, PIER_END);
    }

    private static void tower(Sculpt s, boolean before) {
        s.fill(Sdf.cylinder(TX + 0.5, TZ + 0.5, 5.9, F - 3, F), Lodge.FOOT);
        for (int y = F + 1; y <= TOP; y++) {
            double r = radius(y);
            int band = (y - F - 1 - (before && y > F + 14 ? 1 : 0)) / 5;
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > r) continue;
                if (d <= r - 1.15) s.set(TX + dx, y, TZ + dz, Sculpt.AIR);
                else if (y <= F + 2) s.set(TX + dx, y, TZ + dz, Lodge.BRICK);
                else {
                    // A slit where the stair passes, on four sides in turn.
                    boolean slit = y % 5 >= 3 && (band % 2 == 0 ? dz == 0 && dx != 0 : dx == 0 && dz != 0) && y > F + 5;
                    s.set(TX + dx, y, TZ + dz, slit ? Blocks.GLASS_PANE : band % 2 == 0 ? Blocks.CALCITE : Blocks.ORANGE_TERRACOTTA);
                }
            }
        }
        for (int x = TX - 3; x <= TX + 3; x++) for (int z = TZ - 3; z <= TZ + 3; z++) if (Math.hypot(x - TX, z - TZ) < 3.6) s.set(x, F, z, Lodge.BOARDS);
        // The gallery's floor goes on first and the stair cuts its own way through it.
        s.fill(Sdf.cylinder(TX + 0.5, TZ + 0.5, 6.2, TOP, TOP), Mix.of(Blocks.SPRUCE_PLANKS));
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            double d = Math.hypot(dx, dz);
            if (d <= 6.2 && d > 5.2) s.set(TX + dx, TOP, TZ + dz, Blocks.WAXED_CUT_COPPER);
            if (d <= 5 && d > 3.8) s.set(TX + dx, TOP - 1, TZ + dz, Blocks.WAXED_CUT_COPPER);
        }
        s.box(TX, F + 1, TZ, TX, TOP - 1, TZ, Lodge.POST);
        stair(s);
        s.ringRail(TX + 0.5, TZ + 0.5, 6.2, TOP + 1, Blocks.SPRUCE_FENCE.defaultBlockState(), a -> false);
    }

    /** Half a step at a time round the post, twelve to a turn, so that there is room to jump under the next one. */
    private static void stair(Sculpt s) {
        for (int half = 0; half < 2 * (TOP - F); half++) {
            int y = F + 1 + half / 2;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                // The first step is beside the way in from the cottage, which comes from the west.
                if (dx == 0 && dz == 0 || Math.floorMod(Math.round(Math.atan2(dz, dx) / Math.PI * 6), 12) != (7 + half) % 12) continue;
                s.set(TX + dx, y, TZ + dz, slab(Blocks.SPRUCE_SLAB, half % 2 == 1));
                s.clear(TX + dx, y + 1, TZ + dz, TX + dx, Math.min(y + 4, TOP + 4), TZ + dz);
            }
        }
    }

    private static void lamp(Sculpt s) {
        int y0 = TOP + 1;
        // The lamp room stands on four legs over the gallery, so that the stair comes out under it.
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            double d = Math.hypot(dx, dz);
            int x = TX + dx, z = TZ + dz;
            if (d < 4.3) s.set(x, y0 + 4, z, d > 3.3 ? Blocks.WAXED_CUT_COPPER : Blocks.SPRUCE_PLANKS);
            if (Math.abs(dx) == 3 && Math.abs(dz) == 2 || Math.abs(dx) == 2 && Math.abs(dz) == 3) s.box(x, y0, z, x, y0 + 3, z, Lodge.POST);
            if (d > 2.7 && d < 3.7) s.box(x, y0 + 5, z, x, y0 + 8, z, dx == 0 || dz == 0 ? Mix.of(Blocks.WAXED_CUT_COPPER) : Mix.of(Blocks.GLASS));
            for (int h = 0; h < 4; h++) if (d < 4.4 - h * 1.15) s.set(x, y0 + 9 + h, z, Blocks.WAXED_CUT_COPPER);
            if (d < 1.5) s.box(x, y0 + 6, z, x, y0 + 7, z, d < 0.5 ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN);
        }
        s.set(TX, y0 + 5, TZ, Blocks.WAXED_COPPER_BLOCK);
        s.set(TX, y0 + 8, TZ, Blocks.WAXED_COPPER_BLOCK);
        s.set(TX, y0 + 13, TZ, Blocks.LIGHTNING_ROD);
    }

    private static void room(Sculpt s) {
        for (BlockPos p : BOOKS) s.set(p.getX(), p.getY(), p.getZ(), facing(Blocks.CHISELED_BOOKSHELF, Direction.EAST));
        s.set(LOG.getX(), LOG.getY(), LOG.getZ(), facing(Blocks.LECTERN, Direction.EAST).setValue(BlockStateProperties.HAS_BOOK, true));
        s.set(X0 + 1, F + 1, Z1 - 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(X0 + 1, F + 2, Z1 - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        // His bed, a stove and a chest of things the sea brought.
        s.set(X1 - 2, F + 1, Z1 - 1, facing(Blocks.WHITE_BED, Direction.WEST).setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        s.set(X1 - 1, F + 1, Z1 - 1, facing(Blocks.WHITE_BED, Direction.WEST).setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        s.set(X1 - 1, F + 1, Z0 + 1, facing(Blocks.SMOKER, Direction.WEST));
        s.set(X1 - 1, F + 2, Z0 + 1, Blocks.SEA_PICKLE.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, false).setValue(BlockStateProperties.PICKLES, 3));
        for (Exhibit e : EXHIBITS) s.set(e.plinth().getX(), e.plinth().getY(), e.plinth().getZ(), Blocks.CHISELED_STONE_BRICKS);
        // The beam the winners' lamps hang from.
        s.box(X0 + 1, F + 5, CZ, X1 - 1, F + 5, CZ, Lodge.POST.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.set(X1 - 2, F + 4, CZ, Lodge.HANGING);
        for (int z : new int[] {Z0 + 2, Z1 - 2}) for (int x : new int[] {X0 + 2, X1 - 4}) Lodge.hang(s, x, F + 6, z, 1);
        for (int x = X0 + 7; x <= X0 + 10; x++) for (int z = CZ - 1; z <= CZ + 1; z++) s.set(x, F + 1, z, (x + z) % 2 == 0 ? Blocks.LIGHT_BLUE_CARPET : Blocks.WHITE_CARPET);
    }
}
