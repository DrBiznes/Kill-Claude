package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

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
 * The landing (docs/HUB.md §2): a pier into the bay with Claude's first ship beside it, and at its foot the square where
 * you arrive and a party waits in a row (docs/LOBBY.md). An arch of two masts frames the oak and the gate behind them.
 *
 * <p>Between the row and its camera, nine blocks south, nothing may stand.
 */
public final class HubLanding {
    private static final Plot PLOT = Homestead.plot("landing");
    private static final int G = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    /** The middle of the row, feet on the ground. */
    public static final Vec3 ROW = new Vec3(CX + 0.5, G + 1, CZ + 0.5);
    /** The playground's way back, out of the camera's sight. */
    public static final BlockPos DEV_RETURN = new BlockPos(CX + 8, G + 2, CZ + 3);
    private static final int END = 112;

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
        pier();
        ship();
        Lodge.lawn(s, PLOT);
        site.camera("landing", CX + 16, G + 12, CZ + 34, CX - 2, G + 3, CZ + 6).camera("landing_meet", ROW.x, ROW.y + 0.9, ROW.z + 9, ROW.x, ROW.y + 0.1, ROW.z).camera("landing_ship", CX + 1, G + 4, CZ + 12, CX - 14, G + 6, CZ + 24)
                .camera("landing_back", CX + 0.5, G + 7, CZ - 14, CX - 2, G + 4, CZ + 24);
    }

    /** Planks under the row, stones round it. */
    private void square() {
        Mix stones = Mix.patches(Blocks.STONE_BRICKS, 3, Blocks.COBBLESTONE, 2, Blocks.ANDESITE, 1, Blocks.STONE_BRICKS, 2, Blocks.MOSSY_COBBLESTONE, 1);
        for (int x = CX - 9; x <= CX + 9; x++) {
            for (int z = CZ - 9; z <= CZ + 10; z++) {
                double d = Math.hypot(x - CX, z - CZ);
                if (d < 7.6) s.set(x, G, z, d > 6.6 ? Mix.of(Blocks.STONE_BRICKS) : stones);
            }
        }
        // Bare all the way to the pier: the camera stands low.
        for (int x = CX - 5; x <= CX + 5; x++) for (int z = CZ + 4; z <= CZ + 12; z++) if (Wilds.soil(s.v.at(x, G, z)) || s.v.at(x, G, z).is(Blocks.ROOTED_DIRT)) s.set(x, G, z, stones);
        Lodge.path(s, CX + 0.5, CZ - 6, CX + 0.5, CZ - 11, G, 3.4);
        Lodge.path(s, CX + 6, CZ - 1, CX + 10, CZ - 5, G, 2);
        Lodge.path(s, CX - 6, CZ - 2, CX - 10, CZ - 5, G, 2);
        s.box(CX - 6, G, CZ - 2, CX + 6, G, CZ + 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.box(CX - 5, G, CZ - 1, CX + 5, G, CZ + 1, Blocks.SPRUCE_PLANKS);
        // Four squares of copper, one for each guest.
        for (int i = 0; i < 4; i++) s.set(CX - 4 + i * 2 + (i > 1 ? 2 : 0), G, CZ, before && i == 3 ? Blocks.GRAY_CONCRETE : Blocks.WAXED_CUT_COPPER);
        for (int side : new int[] {-1, 1}) {
            Lodge.bench(s, CX + side * 8, G + 1, CZ - 1, side < 0 ? Direction.EAST : Direction.WEST);
            Wilds.lamp(s, CX + side * 7, G + 1, CZ + 5);
        }
        // For letters that are too early.
        s.set(CX - 7, G + 1, CZ - 5, Blocks.SPRUCE_FENCE);
        s.set(CX - 7, G + 2, CZ - 5, facing(Blocks.BARREL, Direction.SOUTH));
        String key = "killclaude.hub." + (before ? "before" : "after") + ".sign.";
        s.sign(CX - 7, G + 1, CZ - 4, Direction.SOUTH, key + "meet", 4);
        s.sign(CX + 5, G + 1, CZ - 8, Direction.SOUTH, key + "map", 4);
        s.sign(CX - 5, G + 1, CZ - 8, Direction.SOUTH, key + "welcome", 4);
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

    private void pier() {
        for (int z = CZ + 8; z <= END; z++) {
            for (int x = CX - 3; x <= CX + 3; x++) {
                boolean side = Math.abs(x - CX) == 3;
                if (z < CZ + 11 && s.v.isFull(x, G, z) && !Wilds.soil(s.v.at(x, G, z)) && !s.v.at(x, G, z).is(Blocks.SAND)) continue;
                s.set(x, G, z, before && z == 103 && x > CX ? Mix.of(Blocks.GRAY_CONCRETE) : side ? Mix.of(Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z)) : Mix.of(Blocks.SPRUCE_PLANKS));
                s.clear(x, G + 1, z, x, G + 4, z);
            }
        }
        // A head at the end, wide enough to sit and fish.
        for (int x = CX - 6; x <= CX + 6; x++) for (int z = END - 5; z <= END; z++) s.set(x, G, z, x == CX - 6 || x == CX + 6 || z == END ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
        for (int z = 95; z <= END; z += 4) {
            int half = z > END - 6 ? 6 : 3;
            for (int side : new int[] {-1, 1}) {
                int x = CX + side * (half + 1);
                for (int y = G + 1; y > 60 && !s.v.isFull(x, y, z); y--) s.set(x, y, z, Blocks.SPRUCE_LOG);
                if ((z - 95) % 8 == 0) s.set(x, G + 2, z, Blocks.LANTERN);
                else s.set(x, G + 2, z, slab(Blocks.SPRUCE_SLAB, false));
            }
        }
        for (int z = END - 5; z <= END; z++) for (int x : new int[] {CX - 6, CX + 6}) if (!(x < CX && z < END - 1)) s.set(x, G + 1, z, Blocks.SPRUCE_FENCE);
        for (int x = CX - 5; x <= CX + 5; x++) if (Math.abs(x - CX) > 1) s.set(x, G + 1, END, Blocks.SPRUCE_FENCE);
        // A ladder for whoever fell in.
        for (int y = G; y >= Homestead.SEA - 1; y--) s.set(CX, y, END + 1, facing(Blocks.LADDER, Direction.SOUTH));
        Lodge.clutter(s, CX + 4, G + 1, END - 2, Direction.WEST);
        s.set(CX + 4, G + 1, END - 4, Blocks.CARTOGRAPHY_TABLE);
        Lodge.bench(s, CX, G + 1, END - 3, Direction.SOUTH);
        site.labels.put("fisher", new Vec3(CX - 3.5, G + 1, END - 0.5));
    }

    /** The ship he came with: small, round, one sail. The hull is a lathe along its keel, cut off flat at the deck. */
    private void ship() {
        double cx = CX - 13, cz = 104;
        int deck = G, half = 11;
        for (int z = (int) cz - half; z <= cz + half; z++) {
            double t = (z - cz) / half, bow = Math.max(0, t), stern = Math.max(0, -t);
            double wide = 4.3 * Math.sqrt(Math.max(0, 1 - Math.pow(bow, 2.4))) * (1 - 0.35 * stern * stern);
            int rail = deck + 1 + (int) Math.round(bow * bow * 3 + stern * stern * 1.6), keel = Homestead.SEA - 3 + (int) Math.round(bow * bow * 4 + stern * stern * 2);
            for (int x = (int) (cx - 5); x <= cx + 5; x++) {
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
        int mx = (int) cx, mz = (int) cz + 1, foot = deck;
        s.box(mx, foot - 1, mz, mx, foot + 17, mz, Blocks.SPRUCE_LOG);
        // A square sail full of wind, on two yards, with the smile he puts on everything he likes.
        int low = foot + 5, high = foot + 14;
        for (int y : new int[] {low - 1, high + 1}) s.box(mx - 6, y, mz + 1, mx + 6, y, mz + 1, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int x = mx - 5; x <= mx + 5; x++) {
            for (int y = low; y <= high; y++) {
                double u = (x - mx) / 5.6, v = (y - (low + high) / 2.0) / 5.6;
                int belly = (int) Math.round(3.2 * Math.max(0, 1 - u * u) * Math.max(0, 1 - v * v));
                boolean eye = Math.abs(x - mx) == 2 && y >= low + 5 && y <= low + 6, mouth = y == low + 2 && Math.abs(x - mx) <= 1 || y == low + 3 && Math.abs(x - mx) == 2;
                Block wool = eye || mouth ? Blocks.BROWN_WOOL : before && x == mx + 4 && y > low + 6 ? Blocks.LIGHT_GRAY_WOOL : (y - low) % 5 == 4 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL;
                s.set(x, y, mz + 1 + belly, wool);
            }
        }
        for (int k = 1; k <= 4; k++) s.set(mx, foot + 17, mz - k, k < 4 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
        s.set(mx, foot + 18, mz, Blocks.LANTERN);
        // On deck: a wheel's worth of stern, a hatch, and what he had with him.
        for (int z = (int) cz - 9; z <= cz - 7; z++) for (int x = mx - 2; x <= mx + 2; x++) if (s.v.isAir(x, deck, z)) s.set(x, deck, z, slab(Blocks.SPRUCE_SLAB, true));
        s.set(mx, deck, mz - 3, facing(Blocks.SPRUCE_TRAPDOOR, Direction.NORTH));
        s.set(mx + 2, deck, mz + 3, facing(Blocks.CHEST, Direction.WEST));
        s.set(mx - 2, deck, mz + 3, Blocks.CRAFTING_TABLE);
        s.set(mx - 2, deck, mz - 4, facing(Blocks.ORANGE_BED, Direction.NORTH).setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        s.set(mx - 2, deck, mz - 3, facing(Blocks.ORANGE_BED, Direction.NORTH).setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        // The way over from the pier.
        BlockState plank = slab(Blocks.SPRUCE_SLAB, true);
        for (int x = mx + 4; x < CX - 3; x++) for (int z = mz - 1; z <= mz; z++) {
            s.set(x, deck, z, plank);
            s.clear(x, deck + 1, z, x, deck + 2, z);
        }
        s.sign(CX - 3, G + 1, mz + 2, Direction.EAST, "killclaude.hub.sign.ship", 4);
    }
}
