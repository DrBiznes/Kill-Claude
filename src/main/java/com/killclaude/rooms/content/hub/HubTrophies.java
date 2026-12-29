package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The trophy house (docs/HUB.md §2), to be taken down (§2b): achievements and challenges, as things on shelves. A round room under a hat of
 * copper, with two rings of shelves: achievements on the lower one. The upper one is empty since the bosses moved to the museum. What stands there is drawn by each player's
 * own game ({@code world/hub/keepsakes/client}). One thing is there from the start: it is for coming here.
 *
 * <p>In the wrong version the tip of the roof leans.
 */
public final class HubTrophies {
    private static final Plot PLOT = Homestead.plot("trophies");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z(), EAVE = F + 7;
    private static final double WALL = 5.5;

    /** The places of the lower ring, each from the door round to the left. A trophy stands in that block. */
    private static final List<BlockPos> LOWER = lower();
    /** How many of the {@link #SHELVES} are on the lower ring. The others are the upper one's. */
    public static final int RING = LOWER.size();
    /** Every free place on a shelf: the lower ring, then the upper one, which goes on over the door, then a board under the roof. */
    public static final List<BlockPos> SHELVES = shelves();

    private static List<BlockPos> shelves() {
        List<BlockPos> out = new ArrayList<>(LOWER);
        for (BlockPos p : LOWER) out.add(p.above(3));
        for (int dz = -2; dz <= 2; dz++) out.add(new BlockPos(CX - 5, F + 5, CZ + dz));
        // There are more bosses than that by now: a third board, across the back, under the roof.
        for (BlockPos p : LOWER) if (p.getX() > CX + 1) out.add(p.above(5));
        return List.copyOf(out);
    }

    private static List<BlockPos> lower() {
        List<BlockPos> ring = new ArrayList<>();
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 4.45 && d <= WALL && !(dx < 0 && Math.abs(dz) < 3)) ring.add(new BlockPos(CX + dx, F + 2, CZ + dz));
        }
        ring.sort(Comparator.comparingDouble(p -> Math.floorMod((long) Math.round(Math.toDegrees(Math.atan2(p.getZ() - CZ, p.getX() - CX)) + 180), 360L)));
        return List.copyOf(ring);
    }

    /** The middle of the floor, at foot height. */
    public static final BlockPos MIDDLE = new BlockPos(CX, F + 1, CZ);

    /** The place that is taken: the prize for coming. */
    public static final int FIRST = RING / 2;

    private HubTrophies() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double d = Math.hypot(dx, dz);
                int x = CX + dx, z = CZ + dz;
                if (d > 7.3) continue;
                s.box(x, F - 2, z, x, F - 1, z, Lodge.FOOT);
                if (d > 6.6) {
                    s.set(x, F, z, Lodge.BRICK);
                    continue;
                }
                s.set(x, F, z, d > WALL ? Lodge.BRICK : d > 3.4 && d < 4.45 ? Mix.of(Blocks.STRIPPED_SPRUCE_WOOD) : Lodge.BOARDS);
                s.clear(x, F + 1, z, x, EAVE + 14, z);
                if (d <= WALL) continue;
                boolean post = Math.floorMod(Math.round(Math.toDegrees(Math.atan2(dz, dx))) + 11, 45) < 11;
                for (int y = F + 1; y <= EAVE; y++) {
                    if (y <= F + 2) s.set(x, y, z, Lodge.BRICK);
                    else if (post) s.set(x, y, z, Lodge.POST);
                    // Light comes in over the shelves.
                    else if (y == EAVE - 1) s.set(x, y, z, Blocks.GLASS_PANE);
                    else s.set(x, y, z, y == EAVE ? Mix.of(Blocks.SPRUCE_PLANKS) : Lodge.FILL);
                }
            }
        }
        hat(s, before);
        Lodge.doorway(s, CX - 6, F, CZ, Direction.WEST, 1, 3);
        // Shelves: a counter below, a board above.
        for (int i = 0; i < SHELVES.size(); i++) {
            BlockPos p = SHELVES.get(i);
            if (i < RING) s.set(p.getX(), F + 1, p.getZ(), i % 4 == 2 ? Mix.of(Blocks.CHISELED_BOOKSHELF) : Mix.of(Blocks.STRIPPED_SPRUCE_WOOD));
            else s.set(p.getX(), p.getY() - 1, p.getZ(), slab(Blocks.SPRUCE_SLAB, true));
        }
        BlockPos first = SHELVES.get(FIRST);
        s.set(first.getX(), first.getY(), first.getZ(), Blocks.POTTED_DEAD_BUSH);
        s.chat(first.getX() - 1, F + 1, first.getZ() + 2, "killclaude.hub.trophies.first");
        // In the middle, a cushion for the best one there will ever be.
        s.box(CX, F + 1, CZ, CX, F + 1, CZ, Blocks.CHISELED_STONE_BRICKS);
        s.set(CX, F + 2, CZ, Blocks.RED_CARPET);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(CX + d.getStepX(), F + 1, CZ + d.getStepZ(), slab(Blocks.STONE_BRICK_SLAB, false));
        for (int dx : new int[] {-1, 1}) for (int dz : new int[] {-1, 1}) s.set(CX + dx, F + 1, CZ + dz, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2).setValue(BlockStateProperties.LIT, true));
        s.wallSign(CX - 7, F + 3, CZ - 2, Direction.WEST, "killclaude.hub.trophies.sign", 4);
        s.set(CX - 7, F + 4, CZ + 2, facing(Blocks.YELLOW_WALL_BANNER, Direction.WEST));
        Lodge.path(s, CX - 7.5, CZ + 0.5, CX - PLOT.radius() - 2, CZ + 0.5, F, 2);
        Lodge.lawn(s, PLOT, (x, z) -> x < CX - 6 && Math.abs(z - CZ) < 3);
        site.arrival("trophies", CX - 8.5, F + 1, CZ + 0.5, -90);
        site.camera("tro_out", CX - 18, F + 6, CZ + 12, CX, F + 7, CZ).camera("tro_in", CX - 5, F + 3.4, CZ + 0.5, CX + 4, F + 3, CZ + 0.5).camera("tro_back", CX + 4, F + 4, CZ + 3, CX - 4, F + 3, CZ - 3).camera("tro_up", CX - 3, F + 2.5, CZ + 2, CX + 1, F + 12, CZ - 1);
    }

    /** Steep, a little hollow like a witch's, with a ball on top. */
    private static void hat(Sculpt s, boolean before) {
        int high = 13;
        for (int h = 0; h <= high; h++) {
            double t = h / (double) high, r = 7.6 * Math.pow(1 - t, 1.35) + 0.35, in = h == high ? 0 : h == 0 ? WALL : 7.6 * Math.pow(1 - (h + 1.0) / high, 1.35) - 0.7;
            int lean = before && h > high - 3 ? 1 : 0;
            for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > r || d < in) continue;
                Block tile = s.roll(CX + dx, EAVE + 1 + h, CZ + dz, 1621) < 0.05 ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.WAXED_CUT_COPPER;
                s.set(CX + dx + lean, EAVE + 1 + h, CZ + dz, h == 0 && d > 6.6 ? Mix.of(slab(Blocks.WAXED_CUT_COPPER_SLAB, false)) : Mix.of(tile));
            }
        }
        int lean = before ? 1 : 0;
        s.set(CX + lean, EAVE + high + 2, CZ, Blocks.GOLD_BLOCK);
        s.set(CX + lean, EAVE + high + 3, CZ, Blocks.LIGHTNING_ROD);
        // A beam to hang the light from, and the light.
        for (int dx = -5; dx <= 5; dx++) s.set(CX + dx, EAVE + 1, CZ, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int dx : new int[] {-3, 0, 3}) Lodge.hang(s, CX + dx, EAVE, CZ, 1);
    }
}
