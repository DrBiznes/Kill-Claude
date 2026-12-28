package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.CachePalette;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the tide is for (docs/layers/cache/README.md §3). Low: the lagoon's floor, with a way under the causeway and a den under
 * the mound. High: two rafts lie level with the sand and are bridges to the chest's sides.
 */
final class CacheLagoon {
    private CacheLagoon() {}

    private static final int FLOOR = Cache.LAGOON_FLOOR, WATER = Cache.LAGOON_WATER;

    /** Every column of the two rafts, at the low water's height. */
    static final Set<BlockPos> RAFTS = rafts();

    private static Set<BlockPos> rafts() {
        Set<BlockPos> out = new LinkedHashSet<>();
        for (int side = -1; side <= 1; side += 2) for (int r = 47; r <= 56; r++) for (int z = -2; z <= 2; z++) out.add(new BlockPos(side * r, WATER, z));
        return Set.copyOf(out);
    }

    /** Logs along both sides and across the ends, planks between. */
    static BlockState raft(BlockPos cell) {
        boolean end = Math.abs(cell.getX()) == 47 || Math.abs(cell.getX()) == 56;
        if (end) return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        if (Math.abs(cell.getZ()) == 2) return Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        return Blocks.SPRUCE_PLANKS.defaultBlockState();
    }

    static void build(Site site, Sculpt s) {
        for (BlockPos cell : RAFTS) s.set(cell.getX(), WATER + 1, cell.getZ(), raft(cell));
        // From each raft's end up to the chest.
        for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 5; i++) for (int z = -2; z <= 2; z++) {
            int x = side * (46 - i), y = Cache.SAND + i;
            s.box(x, FLOOR - 1, z, x, y - 1, z, CachePalette.ROCK);
            s.set(x, y, z, Math.abs(z) == 2 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
            s.clear(x, y + 1, z, x, Cache.MOUND + 3, z);
        }
        underCauseway(s);
        den(site, s);
        site.onSetup.add(CacheTide::setup);
        site.camera("raft", -66, 50, 12, -46, 43, -2).camera("den", 13.5, 41.5, -50, 13.5, 42, -34);
    }

    /** So the lagoon's floor goes all the way round. */
    private static void underCauseway(Sculpt s) {
        for (int x = -8; x <= 8; x++) for (int z = 50; z <= 52; z++) {
            s.set(x, FLOOR - 1, z, Blocks.SANDSTONE);
            s.set(x, FLOOR, z, x % 6 == 0 && z == 51 ? Blocks.SEA_LANTERN : Blocks.SAND);
            s.set(x, WATER, z, Blocks.WATER);
            s.clear(x, WATER + 1, z, x, WATER + 2, z);
        }
        for (int side = -1; side <= 1; side += 2) for (int z = 49; z <= 53; z += 4) s.box(side * 6, FLOOR, z, side * 6, WATER + 3, z, Blocks.DARK_OAK_LOG);
    }

    /** Every hollow a tide could run down into holds water from the start, or the first tide would fill it and leave it full. Once everything else stands. */
    static void still(Site site, Sculpt s) {
        for (BlockPos p : CacheTide.reach(site)) if (p.getY() <= WATER) s.set(p.getX(), p.getY(), p.getZ(), Blocks.WATER);
    }

    /** A cave in the mound's north side. Its back is higher than any tide, so nobody is ever caught in it. */
    private static void den(Site site, Sculpt s) {
        int x = 13, back = -34;
        s.fill(Sdf.box(x - 7, FLOOR - 1, -42, x + 7, Cache.MOUND - 1, back + 5), CachePalette.ROCK);
        s.carve(Sdf.box(x - 1, WATER, -48, x + 1, WATER + 2, -40));
        s.carve(Sdf.ellipsoid(x + 0.5, 43, -36, 5.8, 3.9, 5.6));
        for (int dx = -6; dx <= 6; dx++) for (int z = -42; z <= back + 4; z++) {
            int top = Math.min(Cache.SAND - 1, WATER + Math.max(0, z + 40));
            for (int y = FLOOR; y <= top; y++) if (s.v.isAir(x + dx, y, z)) s.set(x + dx, y, z, y == top ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE);
            // The mound's floor stays whole over it.
            for (int y = Cache.MOUND - 1; y <= Cache.MOUND; y++) if (s.v.isAir(x + dx, y, z)) s.set(x + dx, y, z, Blocks.SANDSTONE);
        }
        for (int z = -48; z <= -41; z++) for (int dx = -1; dx <= 1; dx++) {
            s.set(x + dx, FLOOR, z, Blocks.SAND);
            s.set(x + dx, WATER, z, z > -43 ? Blocks.SMOOTH_SANDSTONE : Blocks.WATER);
        }
        s.set(x - 4, Cache.SAND, -35, Blocks.LANTERN);
        s.set(x + 4, Cache.SAND, -35, Blocks.LANTERN);
        site.lootChest("lagoon_den", x, Cache.SAND, back, Direction.NORTH, Site.Reach.HIDDEN);
    }
}
