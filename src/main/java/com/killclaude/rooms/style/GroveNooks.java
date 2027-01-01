package com.killclaude.rooms.style;

import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A world's wild grove, each dressed as its world (docs/RANCH.md §2b): a run puts a node on each of its three stands, so the stands and
 * the air over them are what {@code LevelChecks} asks for.
 *
 * <p>{@code f} is feet, level with the ground in the middle; {@code faces} the side people come from.
 */
public final class GroveNooks {
    private GroveNooks() {}

    /** Floor, the three stands with a bare row in front of them, and the grove itself. */
    private static ShrineNooks.Spot grove(Site site, Sculpt s, int x, int f, int z, Direction faces, Block floor, Block edge, Block fill, Block stand) {
        ShrineNooks.Spot p = new ShrineNooks.Spot(s, x, f, z, faces);
        for (int ahead = -3; ahead <= 2; ahead++) for (int across = -3; across <= 3; across++) {
            boolean rim = ahead == -3 || ahead == 2 || Math.abs(across) == 3;
            p.set(ahead, -1, across, rim ? edge : floor);
            for (int y = f - 2; y > f - 8 && s.v.isAir(p.wx(ahead, across), y, p.wz(ahead, across)); y--) s.set(p.wx(ahead, across), y, p.wz(ahead, across), fill);
            s.clear(p.wx(ahead, across), f, p.wz(ahead, across), p.wx(ahead, across), f + 6, p.wz(ahead, across));
        }
        for (BlockPos node : new Site.Grove(new BlockPos(x, f, z), faces).nodes()) s.set(node.getX(), node.getY() - 1, node.getZ(), stand.defaultBlockState());
        site.grove(x, f, z, faces);
        // Where a playground run starts to see it.
        site.arrival("grove", x + 0.5 + faces.getStepX() * 2, f, z + 0.5 + faces.getStepZ() * 2, faces.getOpposite().toYRot());
        Direction side = faces.getClockWise();
        site.camera("grove", x + 0.5 + faces.getStepX() * 5.5 + side.getStepX() * 1.5, f + 3.0, z + 0.5 + faces.getStepZ() * 5.5 + side.getStepZ() * 1.5, x + 0.5, f + 1.5, z + 0.5);
        return p;
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    /** A crown of leaves or of anything, round a point behind the stands. */
    private static void crown(ShrineNooks.Spot p, int ahead, int up, int across, int radius, BlockState state) {
        for (int a = -radius; a <= radius; a++) for (int c = -radius; c <= radius; c++) for (int y = 0; y <= 1; y++) {
            if (Math.abs(a) + Math.abs(c) + y <= radius + 1) p.set(ahead + a, up + y, across + c, state);
        }
    }

    /** The Terraces: a cherry tree with a bees' nest, its petals all over the ground. */
    public static void blossom(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        ShrineNooks.Spot p = grove(site, s, x, f, z, faces, Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK, Blocks.DIRT, Blocks.STRIPPED_CHERRY_WOOD);
        for (int up = 0; up <= 3; up++) p.set(-3, up, -1, Blocks.CHERRY_LOG);
        crown(p, -3, 4, -1, 2, leaves(Blocks.CHERRY_LEAVES));
        p.set(-3, 2, 0, Blocks.BEE_NEST);
        p.set(-3, 0, 2, leaves(Blocks.FLOWERING_AZALEA_LEAVES));
        p.set(1, 0, -3, Blocks.PINK_PETALS);
        p.set(-1, 0, 3, Blocks.PINK_PETALS);
        p.set(-2, 0, 1, Blocks.PINK_PETALS);
        p.set(2, 0, 3, Blocks.LANTERN);
    }

    /** The Sandbox: a palm over the sand, and what the tide left. */
    public static void shore(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        ShrineNooks.Spot p = grove(site, s, x, f, z, faces, Blocks.SAND, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.CUT_SANDSTONE);
        for (int up = 0; up <= 4; up++) p.set(-3, up, 2, Blocks.JUNGLE_LOG);
        crown(p, -3, 5, 2, 2, leaves(Blocks.JUNGLE_LEAVES));
        p.set(-2, 4, 2, Blocks.BROWN_WOOL);
        p.set(-3, 4, 1, Blocks.BROWN_WOOL);
        p.set(-3, 0, -2, Blocks.BRAIN_CORAL_BLOCK);
        p.set(-2, 0, -3, Blocks.SEA_LANTERN);
        p.set(1, 0, 3, Blocks.DEAD_BUSH);
    }

    /** The Frontier: a lode in a red rock, with a cactus beside it. */
    public static void lode(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        ShrineNooks.Spot p = grove(site, s, x, f, z, faces, Blocks.RED_SAND, Blocks.RED_SANDSTONE, Blocks.RED_SANDSTONE, Blocks.POLISHED_ANDESITE);
        for (int across = -2; across <= 2; across++) for (int up = 0; up <= 3 - Math.abs(across); up++) {
            p.set(-3, up, across, (across + up) % 3 == 0 ? Blocks.RAW_IRON_BLOCK : Blocks.ANDESITE);
        }
        p.set(-1, -1, 3, Blocks.RED_SAND);
        p.set(-1, 0, 3, Blocks.CACTUS);
        p.set(-1, 1, 3, Blocks.CACTUS);
        p.set(-2, 0, -3, Blocks.BARREL);
        p.set(-2, 1, -3, Blocks.LANTERN);
    }

    /** Cold Storage: spikes of blue ice out of the snow, and a sack crate from the cocoa hut. */
    public static void frost(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        ShrineNooks.Spot p = grove(site, s, x, f, z, faces, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.POLISHED_DIORITE);
        int[] tall = {2, 4, 1, 3, 2};
        for (int across = -2; across <= 2; across++) for (int up = 0; up < tall[across + 2]; up++) p.set(-3, up, across, Blocks.BLUE_ICE);
        p.set(-2, 0, 3, Blocks.BARREL);
        p.set(-2, 0, -3, Blocks.SOUL_LANTERN);
        p.set(0, 0, -3, Blocks.SPRUCE_FENCE);
        p.set(0, 1, -3, Blocks.LANTERN);
    }

    /** Fine Print: a paper tree on a card floor, and an inkwell that spilled. */
    public static void leaf(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        ShrineNooks.Spot p = grove(site, s, x, f, z, faces, PaperBlocks.CARD_PALE.get(), PaperBlocks.BAND.get(), PaperBlocks.CARD.get(), PaperBlocks.CARD.get());
        for (int up = 0; up <= 3; up++) p.set(-3, up, 1, Blocks.STRIPPED_BIRCH_LOG);
        crown(p, -3, 4, 1, 2, Blocks.WHITE_WOOL.defaultBlockState());
        p.set(-3, 4, -1, Blocks.PURPLE_WOOL);
        p.set(-3, 5, 2, Blocks.PURPLE_WOOL);
        p.set(-2, 0, -2, PaperBlocks.CARD_BLACK.get());
        p.set(1, -1, 3, PaperBlocks.CARD_BLACK.get());
        p.set(-2, 0, 3, PaperBlocks.LANTERN.get());
    }
}
