package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Wilds;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The hub's small finds (docs/HUB.md §2): Claudius's stall by the shore, the dead end in the mine with somebody in it, and the
 * jetty on the mountain lake. The red bridge is {@link HubRedBridge}.
 */
final class HubOddments {
    private HubOddments() {}

    private static final String SIGN = HubOldTown.SIGN;

    static void build(Site site, boolean before) {
        stall(site, site.sculpt, before);
        deadEnd(site, site.sculpt);
        jetty(site, site.sculpt, before);
    }

    /** Claudius sells tungsten cubes. He pays more for them than he asks. */
    private static void stall(Site site, Sculpt s, boolean before) {
        Plot p = Homestead.plot("vend");
        int x = p.x(), z = p.z(), f = p.y() + 1;
        s.box(x - 3, f - 1, z - 1, x + 3, f - 1, z + 2, Blocks.SPRUCE_PLANKS);
        for (int dx : new int[] {-3, 3}) {
            s.box(x + dx, f, z - 1, x + dx, f + 2, z - 1, Blocks.STRIPPED_SPRUCE_LOG);
            s.box(x + dx, f, z + 2, x + dx, f + 3, z + 2, Blocks.STRIPPED_SPRUCE_LOG);
        }
        s.box(x - 2, f, z + 2, x + 2, f + 2, z + 2, Blocks.SPRUCE_PLANKS);
        // Orange, white, orange. In the first version one stripe is there twice.
        for (int dx = -3; dx <= 3; dx++) {
            Block cloth = Math.floorMod(before && dx > 0 ? dx + 1 : dx, 2) == 0 ? Blocks.WHITE_WOOL : Blocks.ORANGE_WOOL;
            s.box(x + dx, f + 3, z - 2, x + dx, f + 3, z - 1, cloth);
            s.box(x + dx, f + 4, z, x + dx, f + 4, z + 2, cloth);
        }
        // The counter. Way in on the right.
        s.box(x - 2, f, z - 1, x + 1, f, z - 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        s.set(x - 2, f + 1, z - 1, CUBE);
        s.set(x + 1, f + 1, z - 1, CUBE);
        s.set(x, f + 1, z - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        // The stock: a pyramid of it, since nobody can move it any more, and a cold box for lemonade.
        s.box(x - 2, f, z + 1, x, f, z + 1, CUBE);
        s.set(x - 1, f + 1, z + 1, CUBE);
        s.box(x + 2, f, z + 1, x + 2, f + 1, z + 1, Blocks.SMOOTH_QUARTZ);
        s.set(x + 2, f + 2, z + 1, Blocks.POTTED_CORNFLOWER);
        s.wallSign(x + 1, f + 1, z + 1, Direction.NORTH, SIGN + "vend.discounts", 4);
        s.wallSign(x - 3, f + 1, z - 2, Direction.NORTH, SIGN + (before ? "vend.price_off" : "vend.price"), 4);
        s.wallSign(x + 3, f + 1, z - 2, Direction.NORTH, SIGN + "vend.delivery", 4);
        s.set(x, f + 3, z, Lodge.HANGING);
        // One was put down on the sand. It is still on its way.
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (dx == 0 || dz == 0) s.set(x - 2 + dx, f - 1, z - 3 + dz > z - 2 ? z - 2 : z - 3 + dz, Blocks.SANDSTONE);
        s.set(x - 2, f - 1, z - 3, Sculpt.AIR);
        s.set(x - 2, f - 2, z - 3, CUBE);
        site.arrival("stall", x + 0.5, f, z - 3.5, 0);
        site.labels.put("claudius", Site.mid(x, f, z));
        Lodge.lawn(s, p);
        site.camera("odd_stall", x + 2.5, f + 2.4, z - 6, x - 0.5, f + 0.8, z);
    }

    /** What nobody can lift. */
    private static final BlockState CUBE = Blocks.NETHERITE_BLOCK.defaultBlockState();

    /** The dead end in the mine. He has been in here for a year. There is a way out behind him, and he has been there too. */
    private static void deadEnd(Site site, Sculpt s) {
        int x = 9, f = 125, z = -132;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > 4.3) continue;
                s.set(x + dx, f - 1, z + dz, Blocks.STONE);
                s.clear(x + dx, f, z + dz, x + dx, f + 2, z + dz);
                // A path, round and round.
                if (d > 1.6 && d < 2.9) s.set(x + dx, f - 1, z + dz, Mix.patches(Blocks.GRAVEL, 3, Blocks.COARSE_DIRT, 2));
            }
        }
        // Days, on a wall he smoothed for it. The last one isn't finished.
        s.box(x - 5, f - 1, z - 2, x - 5, f + 2, z + 2, Blocks.SMOOTH_STONE);
        s.clear(x - 4, f, z - 2, x - 4, f + 2, z + 2);
        for (int i = 0; i < 13; i++) {
            s.set(x - 4, f + 2 - i / 5, z + 2 - i % 5, Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        }
        int[][] notes = {{0, -4, 0}, {3, -2, 1}, {3, 3, 2}, {0, 4, 3}};
        for (int i = 0; i < notes.length; i++) {
            Direction faces = notes[i][2] == 0 ? Direction.SOUTH : notes[i][2] == 3 ? Direction.NORTH : Direction.WEST;
            s.sign(x + notes[i][0], f, z + notes[i][1], faces, SIGN + "lost.note" + (i + 1), 4);
        }
        for (int[] at : new int[][] {{-3, -3}, {-3, 3}, {2, -3}, {2, 3}}) s.set(x + at[0], f, z + at[1], Blocks.TORCH);
        s.set(x - 3, f, z, facing(Blocks.CHEST, Direction.EAST));
        site.arrival("lost", x + 3.5, f, z + 0.5, 90);
        site.labels.put("lost", Site.mid(x, f, z));
        site.camera("odd_lost", x + 3.6, f + 2.3, z - 1.2, x - 3, f + 0.6, z + 1);
    }

    /** Boards out over the water, a bench, and a line that has been in the lake for some time. */
    private static void jetty(Site site, Sculpt s, boolean before) {
        Plot p = Homestead.plot("fishing_spot");
        int z = p.z(), deck = Homestead.UPLAND - 1, in = -56, out = -41;
        // From the plot down one step and out, through whatever the bank does here.
        for (int x = p.x() + 2; x <= out; x++) {
            boolean head = x > out - 4;
            for (int dz = head ? -2 : -1; dz <= (head ? 2 : 1); dz++) {
                int y = x <= in ? deck + 1 : deck;
                s.clear(x, y + 1, z + dz, x, y + 4, z + dz);
                if (x <= in) s.set(x, y, z + dz, Wilds.PATH);
                else s.set(x, y, z + dz, x == out || x == out - 3 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
            }
            if (x > in && (x - in) % 4 == 0) for (int side : new int[] {-1, 1}) post(s, x, deck, z + side * (head ? 3 : 2));
        }
        for (int side : new int[] {-3, 3}) post(s, out, deck, z + side);
        s.set(out, deck + 2, z - 3, Blocks.LANTERN);
        // The rod is a fence, the line is a chain. It is a big fish.
        s.set(out, deck + 1, z + 1, Blocks.SPRUCE_FENCE);
        s.box(out + 1, deck + 2, z + 1, out + 2, deck + 2, z + 1, Blocks.SPRUCE_FENCE);
        s.set(out, deck + 2, z + 1, Blocks.SPRUCE_FENCE);
        s.box(out + 2, deck, z + 1, out + 2, deck + 1, z + 1, Blocks.CHAIN);
        s.set(out + 2, deck - 1, z + 1, Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
        for (int dz = -1; dz <= 1; dz++) s.set(out - 2, deck + 1, z + dz, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
        s.set(out, deck + 1, z + 2, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(out - 1, deck + 1, z + 2, slab(Blocks.SPRUCE_SLAB, false));
        s.sign(in + 1, deck + 1, z - 1, Direction.WEST, SIGN + (before ? "jetty_off" : "jetty"), 4);
        site.arrival("jetty", p.x() + 1.5, p.y() + 1, z + 0.5, -90);
        site.labels.put("jetty", Site.mid(out - 1, deck + 1, z));
        Lodge.lawn(s, p);
        site.camera("odd_jetty", -60, 139, -63, -45, 133, -71).camera("odd_jetty_end", out - 6, deck + 3, z + 0.5, out + 12, deck, z - 1);
    }

    /** A post from the bed of the lake to just over the boards. */
    private static void post(Sculpt s, int x, int deck, int z) {
        BlockState log = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int y = deck + 1; y > deck - 12 && (y >= deck || s.v.isOpen(x, y, z)); y--) s.set(x, y, z, log);
    }
}
