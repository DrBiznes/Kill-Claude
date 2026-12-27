package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.world.hub.bench.Bench;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The workshop (docs/HUB.md §2): the options, as dials on a bench along the back wall. A shed with a saw-tooth roof, so
 * that it reads as a workshop from across the fields, with a cogwheel over the gate and a crane inside.
 *
 * <p>In the wrong version the cogwheel lacks a tooth and one pane of the roof is the wrong glass.
 */
public final class HubWorkshop {
    private static final Plot PLOT = Homestead.plot("workshop");
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int X0 = CX - 8, X1 = CX + 8, Z0 = CZ - 6, Z1 = CZ + 4, EAVE = F + 6, COG = F + 10;
    /** Columns in one tooth of the roof. It climbs a block a column to the east and then drops as glass. */
    private static final int TOOTH = 6;

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubWorkshop(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubWorkshop(site, before).make();
    }

    private static int step(int x) {
        return Math.floorMod(x - X0 + 1, TOOTH);
    }

    private static int roof(int x) {
        return EAVE + step(x);
    }

    private void make() {
        shell();
        roof();
        gate();
        cog();
        // The bench needs its own length of wall and the dials light, nothing else.
        Bench.build(new BlockPos(CX - Bench.LENGTH / 2, F + 1, Z0 + 1), Direction.SOUTH, (at, state) -> s.set(at.getX(), at.getY(), at.getZ(), state));
        inside();
        yard();
        if (before) wrong();
        site.labels.put("tinkerer", Site.mid(CX + 6, F + 1, Z0 + 3));
        site.arrival("workshop", CX + 0.5, F + 1, CZ + 8.5, 180);
        site.camera("work_out", CX + 9, F + 7, CZ + 17, CX, F + 5, CZ).camera("work_front", CX, F + 3, CZ + 18, CX, F + 5, CZ).camera("work_in", CX, F + 3.2, Z1 - 1, CX, F + 2.5, Z0)
                .camera("work_west", CX + 5, F + 4, Z1 - 1, CX - 7, F + 2, Z0 + 3).camera("work_east", CX - 5, F + 4, Z1 - 1, CX + 7, F + 2, Z0 + 3).camera("work_roof", CX + 15, F + 20, CZ + 12, CX, F + 6, CZ);
    }

    private void shell() {
        for (int x = X0; x <= X1; x++) {
            for (int z = Z0; z <= Z1; z++) {
                boolean ex = x == X0 || x == X1, ez = z == Z0 || z == Z1;
                s.box(x, F - 2, z, x, F - 1, z, Lodge.FOOT);
                s.set(x, F, z, Math.floorMod(x - CX, 4) == 0 ? Mix.of(Blocks.STRIPPED_SPRUCE_WOOD) : Lodge.BOARDS);
                s.clear(x, F + 1, z, x, roof(x), z);
                if (!ex && !ez) continue;
                boolean post = ex && ez || ez && Math.abs(x - CX) == 4 || ex && z == CZ - 1;
                BlockState beam = Lodge.POST.setValue(RotatedPillarBlock.AXIS, ez ? Direction.Axis.X : Direction.Axis.Z);
                for (int y = F + 1; y < roof(x); y++) {
                    if (y <= F + 2) s.set(x, y, z, Lodge.BRICK);
                    else if (y == EAVE) s.set(x, y, z, beam);
                    else if (post) s.set(x, y, z, Lodge.POST);
                    // Tall windows in the sides; the back wall belongs to the bench, the front to the gate.
                    else if (ex && y < EAVE) s.set(x, y, z, Blocks.GLASS_PANE);
                    else s.set(x, y, z, Lodge.FILL);
                }
                if (ex && ez) s.box(x, EAVE, z, x, roof(x) - 1, z, Lodge.POST);
            }
        }
    }

    private void roof() {
        for (int x = X0 - 1; x <= X1; x++) {
            int y = roof(x);
            boolean top = step(x) == TOOTH - 1;
            for (int z = Z0 - 1; z <= Z1 + 1; z++) {
                boolean in = z > Z0 && z < Z1;
                if (top) {
                    s.set(x, y, z, Blocks.WAXED_CUT_COPPER);
                    // The glass side of the tooth.
                    if (in) for (int h = EAVE + 1; h < y; h++) s.set(x, h, z, Math.floorMod(z - CZ, 3) == 2 ? Mix.of(Blocks.STRIPPED_SPRUCE_LOG) : Mix.of(Blocks.GLASS_PANE));
                } else {
                    s.set(x, y, z, stairs(s.roll(x, y, z, 1601) < 0.16 ? Blocks.WAXED_EXPOSED_CUT_COPPER_STAIRS : Blocks.WAXED_CUT_COPPER_STAIRS, Direction.EAST, false));
                    if (in && x > X0 && step(x) > 0) s.set(x, y - 1, z, Math.floorMod(z - CZ, 4) == 0 ? Blocks.SPRUCE_WOOD : Blocks.OAK_PLANKS);
                }
            }
            // The gutter where one tooth ends and the next begins rests on a beam.
            if (step(x) == 0 && x > X0) for (int z = Z0 + 1; z < Z1; z++) s.set(x, EAVE - 1, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        // A pipe up through the first tooth.
        s.box(X0 + 2, F + 1, Z0 + 1, X0 + 2, EAVE + 7, Z0 + 1, Lodge.BRICK);
        s.set(X0 + 2, EAVE + 8, Z0 + 1, Blocks.CAMPFIRE);
    }

    /** Wide enough to push something out that has got too big. */
    private void gate() {
        Lodge.doorway(s, CX, F, Z1, Direction.SOUTH, 2, 4);
        for (int side : new int[] {-1, 1}) {
            // The two leaves, slid back along the wall.
            for (int k = 3; k <= 5; k++) for (int y = F + 1; y <= F + 4; y++) s.set(CX + side * (k + 1), y, Z1 + 1, facing(Blocks.SPRUCE_TRAPDOOR, Direction.SOUTH).setValue(BlockStateProperties.OPEN, true));
            s.set(CX + side * 3, F + 5, Z1 + 1, Blocks.WAXED_COPPER_GRATE);
            s.set(CX + side * 3, F + 4, Z1 + 1, Lodge.HANGING);
        }
        for (int x = CX - 6; x <= CX + 6; x++) if (Math.abs(x - CX) != 3) s.set(x, F + 5, Z1 + 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, true));
        s.wallSign(CX - 7, F + 3, Z1 + 1, Direction.SOUTH, "killclaude.hub.workshop.sign", 4);
    }

    /** A cogwheel as big as the gate, over it. It drives nothing. */
    private void cog() {
        int y = COG, z = Z1 + 1;
        // Boards behind it, higher than the roof, or nobody could tell it from the teeth.
        for (int dx = -5; dx <= 5; dx++) for (int h = EAVE + 1; h <= COG + 4; h++) if (h < COG || Math.hypot(dx, h - COG) < 4.8) s.set(CX + dx, h, z - 1, Lodge.FILL);
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                double d = Math.hypot(dx, dy);
                boolean straight = dx == 0 || dy == 0, tooth = straight ? d == 4 : Math.abs(dx) == 3 && Math.abs(dy) == 3;
                if (tooth || d < 3.4 && d > 2.3) s.set(CX + dx, y + dy, z, Blocks.POLISHED_DEEPSLATE);
                else if (d < 0.5) s.set(CX, y, z, Blocks.WAXED_COPPER_BLOCK);
                else if (d < 2.3) s.set(CX + dx, y + dy, z, straight ? Mix.of(Blocks.DEEPSLATE_TILES) : Mix.of(Sculpt.AIR));
            }
        }
    }

    private void inside() {
        // Light over the bench.
        for (int dx : new int[] {-4, 0, 4}) {
            int top = roof(CX + dx) - (step(CX + dx) > 0 ? 2 : 1);
            Lodge.hang(s, CX + dx, top, Z0 + 3, top - EAVE + 1);
        }
        // West: the hot corner.
        s.set(X0 + 1, F + 1, Z0 + 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).setValue(BlockStateProperties.LIT, true));
        s.set(X0 + 1, F + 1, Z0 + 3, facing(Blocks.ANVIL, Direction.NORTH));
        s.set(X0 + 1, F + 1, Z0 + 4, Blocks.SMITHING_TABLE);
        s.set(X0 + 1, F + 1, Z0 + 6, facing(Blocks.STONECUTTER, Direction.EAST));
        s.set(X0 + 1, F + 1, Z0 + 7, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        Lodge.clutter(s, X0 + 1, F + 1, Z1 - 1, Direction.NORTH);
        // East: a shelf of parts, sorted by nothing.
        BlockState[] parts = {Blocks.PISTON.defaultBlockState(), Blocks.REDSTONE_LAMP.defaultBlockState(), facing(Blocks.OBSERVER, Direction.WEST), facing(Blocks.DISPENSER, Direction.WEST), Blocks.NOTE_BLOCK.defaultBlockState(), Blocks.TARGET.defaultBlockState()};
        for (int k = 0; k < parts.length; k++) {
            int z = Z0 + 4 + k;
            if (z >= Z1) break;
            s.set(X1 - 1, F + 1, z, k % 3 == 1 ? facing(Blocks.BARREL, Direction.WEST) : parts[k]);
            s.set(X1 - 1, F + 2, z, slab(Blocks.SPRUCE_SLAB, false));
        }
        s.set(X1 - 1, F + 3, Z0 + 4, Blocks.COMPARATOR);
        s.set(X1 - 1, F + 3, Z0 + 6, Blocks.POTTED_CACTUS);
        s.set(X1 - 1, F + 3, Z0 + 8, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        // The crane, with what it is holding up: somebody's idea of a helper, not finished.
        for (int z = Z0 + 4; z < Z1; z++) s.set(CX - 3, EAVE, z, Blocks.WAXED_COPPER_BLOCK);
        s.box(CX - 3, F + 4, Z0 + 7, CX - 3, EAVE - 1, Z0 + 7, Blocks.CHAIN);
        s.set(CX - 3, F + 3, Z0 + 7, facing(Blocks.CARVED_PUMPKIN, Direction.SOUTH));
        s.set(CX - 3, F + 1, Z0 + 7, Blocks.WAXED_COPPER_BLOCK);
        s.set(CX - 3, F + 2, Z0 + 7, Blocks.WAXED_CUT_COPPER);
        s.set(CX - 4, F + 2, Z0 + 7, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        // Where you stand when you turn the dials.
        for (int x = CX - 4; x <= CX + 4; x++) s.set(x, F + 1, Z0 + 3, Blocks.ORANGE_CARPET);
    }

    private void yard() {
        Lodge.path(s, CX + 0.5, Z1 + 3.5, CX + 0.5, CZ + PLOT.radius() + 2, F, 2.4);
        Lodge.lawn(s, PLOT, (x, z) -> z > Z1 && Math.abs(x - CX) < 3);
        // Timber, stacked.
        BlockState log = Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), oak = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        s.box(CX - 7, F + 1, CZ + 6, CX - 5, F + 1, CZ + 7, log);
        s.box(CX - 7, F + 2, CZ + 6, CX - 5, F + 2, CZ + 6, oak);
        // A door he built to see whether it opens. It does.
        s.set(CX + 5, F, CZ + 7, Blocks.STONE_BRICKS);
        for (int dx : new int[] {4, 6}) s.box(CX + dx, F + 1, CZ + 7, CX + dx, F + 3, CZ + 7, Blocks.STRIPPED_OAK_LOG);
        s.set(CX + 5, F + 3, CZ + 7, Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.set(CX + 5, F + 1, CZ + 7, facing(Blocks.OAK_DOOR, Direction.SOUTH));
        s.set(CX + 5, F + 2, CZ + 7, facing(Blocks.OAK_DOOR, Direction.SOUTH).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    /** Small enough that you need a second look. */
    private void wrong() {
        s.set(CX + 3, COG + 3, Z1 + 1, Sculpt.AIR);
        s.set(X0 + 4, EAVE + 2, CZ, Blocks.MAGENTA_STAINED_GLASS_PANE);
    }
}
