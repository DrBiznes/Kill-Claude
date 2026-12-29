package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The kit pavilion (docs/HUB.md §2b): three open stalls under one roof, one for each starting kit, with whoever teaches it behind the
 * counter. Click any of them for the screen with all three ({@code world/hub/kits}). What a kit is shows from the path already: the
 * forge smokes, the shooting stall has its awning, the library a purple pane.
 *
 * <p>In the wrong version the awning has two red stripes side by side.
 */
public final class HubKits {
    private HubKits() {}

    private static final Plot PLOT = Homestead.plot("storage");
    /** The block you walk on, and the pavilion's middle. */
    private static final int F = PLOT.y(), CX = PLOT.x(), CZ = PLOT.z();
    private static final int X0 = CX - 6, X1 = CX + 6, Z0 = CZ - 4, Z1 = CZ + 2, EAVE = F + 5;
    /** Stalls with a teacher, in the order of {@code StartingSet}: blade, revolver, wand. */
    static final int STALLS = 3;

    /** Where you stand to pick: before the middle stall. The screen shuts when you walk off from here. */
    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F + 1, Z1 + 1.5);

    private static int stall(int i) {
        return CX + (i - 1) * 4;
    }

    /** Where the teacher of a kit stands, behind the counter. */
    public static Vec3 teacher(int i) {
        return new Vec3(stall(i) + 0.5, F + 1, Z0 + 2.5);
    }

    /** Facing the path. */
    public static float teacherYaw(int i) {
        return 0;
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        Mix floor = (x, y, z, seed, depth) -> Blocks.SPRUCE_PLANKS.defaultBlockState();
        Lodge.house(s, F, List.of(new Lodge.Wing(X0, Z0, X1, Z1, EAVE, true, true, 0)), Lodge.FILL, floor, Lodge.SPRUCE);
        Block[] paving = {Blocks.POLISHED_DEEPSLATE, Blocks.PACKED_MUD, Blocks.PURPLE_TERRACOTTA};
        String[] names = {"blade", "revolver", "wand"};
        for (int x = X0; x <= X1; x++) {
            boolean post = Math.floorMod(x - X0, 4) == 0;
            // The back is closed, and every stall puts its own things into it.
            for (int y = F + 1; y < EAVE; y++) s.set(x, y, Z0, post ? Mix.of(Lodge.POST) : y == F + 1 ? Lodge.FOOT : Lodge.FILL);
            if (post) s.box(x, F + 1, Z1, x, EAVE - 1, Z1, Lodge.POST);
            // Between two stalls, as far as the counter.
            if (post && x != X0 && x != X1) for (int z = Z0 + 1; z <= Z0 + 2; z++) s.set(x, F + 1, z, Blocks.SPRUCE_FENCE);
        }
        for (int i = 0; i < STALLS; i++) {
            int c = stall(i);
            for (int x = c - 1; x <= c + 1; x++) for (int z = Z0 + 1; z < Z1; z++) s.set(x, F, z, paving[i]);
            // The counter: open in the middle, so you see who stands behind it.
            for (int x : new int[] {c - 1, c + 1}) s.set(x, F + 1, Z1 - 1, slab(Blocks.SPRUCE_SLAB, true));
            s.set(c, EAVE - 1, Z1 - 1, Lodge.HANGING);
            s.wallSign(c - 2, F + 2, Z1 + 1, Direction.SOUTH, "killclaude.hub." + (before ? "before." : "after.") + "sign." + names[i], 4);
        }
        forge(s, stall(0));
        shooting(s, stall(1), before);
        library(s, stall(2));
        Lodge.path(s, CX + 0.5, Z1 + 1, CX + 0.5, PLOT.approach().getZ() + 3, F, 2.2);
        for (int x = X0; x <= X1; x++) for (int z = Z1 + 1; z <= Z1 + 2; z++) if (s.v.isFull(x, F, z) && s.v.isAir(x, F + 1, z)) s.set(x, F, z, com.killclaude.rooms.style.Wilds.PATH);
        Lodge.lawn(s, PLOT, (x, z) -> z > Z1 && z <= Z1 + 2 && x >= X0 && x <= X1);
        site.arrival("kits", CX + 0.5, F + 1, Z1 + 4.5, 180);
        site.camera("kits_out", CX + 10, F + 6, CZ + 18, CX, F + 3, CZ - 1).camera("kits_front", CX + 0.5, F + 2.7, Z1 + 7, CX + 0.5, F + 2.4, Z0)
                .camera("kits_back", CX - 14, F + 9, CZ - 16, CX, F + 3, CZ);
    }

    /** Blade: a hearth in the back wall, and a chimney that smokes over the roof. */
    private static void forge(Sculpt s, int c) {
        s.box(c - 1, F + 1, Z0, c + 1, EAVE, Z0, Blocks.BRICKS);
        s.box(c, EAVE + 1, Z0, c, EAVE + 5, Z0, Blocks.BRICKS);
        s.set(c, EAVE + 6, Z0, Blocks.CAMPFIRE);
        s.set(c, F + 1, Z0, Blocks.MAGMA_BLOCK);
        s.set(c, F + 2, Z0, Blocks.IRON_BARS);
        s.set(c, F + 3, Z0, Blocks.IRON_BARS);
        s.set(c - 1, F + 1, Z0 + 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(BlockStateProperties.LIT, true));
        s.set(c + 1, F + 1, Z0 + 1, facing(Blocks.ANVIL, Direction.EAST));
        s.set(c - 1, F + 2, Z1 - 1, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
    }

    /** Revolver: a stall at a fair. Straw to shoot into, bottles on the counter, and the awning. */
    private static void shooting(Sculpt s, int c, boolean before) {
        for (int x = c - 1; x <= c + 1; x++) {
            s.set(x, F + 1, Z0, Blocks.HAY_BLOCK);
            s.set(x, F + 2, Z0, x == c ? Blocks.TARGET : Blocks.HAY_BLOCK);
            s.set(x, F + 3, Z0, x == c ? Blocks.HAY_BLOCK : Blocks.TARGET);
            s.set(x, F + 4, Z0, Blocks.HAY_BLOCK);
            // Red and white, whatever the weather.
            boolean red = Math.floorMod(x - c, 2) == 0 || before && x == c - 1;
            s.set(x, EAVE, Z1, red ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
        s.set(c - 1, F + 2, Z1 - 1, Blocks.GREEN_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3));
        s.set(c + 1, F + 2, Z1 - 1, Blocks.BROWN_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2));
        s.set(c + 1, F + 1, Z0 + 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** Wand: books up the back wall round a purple pane. */
    private static void library(Sculpt s, int c) {
        for (int x = c - 1; x <= c + 1; x++) {
            for (int y = F + 1; y <= F + 4; y++) s.set(x, y, Z0, x == c && (y == F + 2 || y == F + 3) ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState() : y == F + 2 ? facing(Blocks.CHISELED_BOOKSHELF, Direction.SOUTH) : Blocks.BOOKSHELF.defaultBlockState());
        }
        s.set(c + 1, F + 1, Z0 + 1, Blocks.ENCHANTING_TABLE);
        s.set(c - 1, F + 1, Z0 + 1, Blocks.AMETHYST_BLOCK);
        s.set(c - 1, F + 2, Z0 + 1, Blocks.AMETHYST_CLUSTER);
        s.set(c + 1, F + 2, Z1 - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        s.set(X1, EAVE, Z1, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
    }
}
