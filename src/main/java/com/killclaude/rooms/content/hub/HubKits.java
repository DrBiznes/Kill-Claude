package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Wilds;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The kit stalls (docs/HUB.md §2b): three open stalls under one roof on the east side of the landing's square, one for each starting
 * kit, with whoever teaches it behind the counter. Click any of them for the screen with all three ({@code world/hub/kits}). What a
 * kit is shows from where you arrive: the forge smokes, the shooting stall has its awning, the library a purple pane.
 *
 * <p>Everything here is laid out by {@code u}, along the row from north to south, and {@code k}, from the front posts back to the
 * wall. They look west, at the square.
 *
 * <p>In the wrong version the awning has two red stripes side by side.
 */
public final class HubKits {
    private HubKits() {}

    private static final Plot PLOT = Homestead.plot("landing");
    /** The block you walk on, the line of the front posts and the row's middle. */
    private static final int F = PLOT.y(), FRONT = PLOT.x() + 10, MZ = PLOT.z(), DEEP = 6, HALF = 6, EAVE = F + 5;
    /** The way the stalls look, and the way their left is when you stand before them. */
    private static final Direction OUT = Direction.WEST, BACK = Direction.EAST, LEFT = Direction.NORTH, RIGHT = Direction.SOUTH;
    /** Stalls with a teacher, in the order of {@code StartingSet}: blade, revolver, wand. */
    static final int STALLS = 3;

    /** Where you stand to pick: before the middle stall. The screen shuts when you walk off from here. */
    public static final Vec3 MIDDLE = new Vec3(FRONT - 0.5, F + 1, MZ + 0.5);
    /** One block from the stalls towards whoever looks at them. */
    public static final Vec3 TOWARDS = new Vec3(OUT.getStepX(), 0, OUT.getStepZ());

    private static int x(int k) {
        return FRONT + k;
    }

    private static int z(int u) {
        return MZ + u;
    }

    private static int stall(int i) {
        return (i - 1) * 4;
    }

    /** Where the teacher of a kit stands, behind the counter. */
    public static Vec3 teacher(int i) {
        return new Vec3(x(4) + 0.5, F + 1, z(stall(i)) + 0.5);
    }

    /** Facing the square. */
    public static float teacherYaw(int i) {
        return OUT.toYRot();
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        ground(s);
        Mix floor = (x, y, z, seed, depth) -> Blocks.SPRUCE_PLANKS.defaultBlockState();
        Lodge.house(s, F, List.of(new Lodge.Wing(x(0), z(-HALF), x(DEEP), z(HALF), EAVE, false, true, 0)), Lodge.FILL, floor, Lodge.SPRUCE);
        Block[] paving = {Blocks.POLISHED_DEEPSLATE, Blocks.PACKED_MUD, Blocks.PURPLE_TERRACOTTA};
        String[] names = {"blade", "revolver", "wand"};
        for (int u = -HALF; u <= HALF; u++) {
            boolean post = Math.floorMod(u + HALF, 4) == 0;
            // The back is closed, and every stall puts its own things into it.
            for (int y = F + 1; y < EAVE; y++) s.set(x(DEEP), y, z(u), post ? Mix.of(Lodge.POST) : y == F + 1 ? Lodge.FOOT : Lodge.FILL);
            if (post) s.box(x(0), F + 1, z(u), x(0), EAVE - 1, z(u), Lodge.POST);
            // Between two stalls, as far as the counter.
            if (post && Math.abs(u) != HALF) for (int k = DEEP - 2; k < DEEP; k++) s.set(x(k), F + 1, z(u), Blocks.SPRUCE_FENCE);
        }
        for (int i = 0; i < STALLS; i++) {
            int c = stall(i);
            for (int u = c - 1; u <= c + 1; u++) for (int k = 1; k < DEEP; k++) s.set(x(k), F, z(u), paving[i]);
            // The counter: open in the middle, so you see who stands behind it.
            for (int u : new int[] {c - 1, c + 1}) s.set(x(1), F + 1, z(u), slab(Blocks.SPRUCE_SLAB, true));
            s.set(x(1), EAVE - 1, z(c), Lodge.HANGING);
            s.wallSign(x(-1), F + 2, z(c - 2), OUT, "killclaude.hub." + (before ? "before." : "after.") + "sign." + names[i], 4);
        }
        forge(s, stall(0));
        shooting(s, stall(1), before);
        library(s, stall(2));
        site.arrival("kits", x(-4) + 0.5, F + 1, z(0) + 0.5, BACK.toYRot());
        site.camera("kits_out", x(-10), F + 6, z(11), x(3), F + 3, z(0)).camera("kits_front", x(-7), F + 2.7, z(0) + 0.5, x(DEEP), F + 2.4, z(0) + 0.5)
                .camera("kits_back", x(18), F + 14, z(-16), x(3), F + 3, z(0)).camera("kits_top", x(-6), F + 30, z(4), x(2), F, z(0));
    }

    /** Level ground under the roof and a paved strip before it, as far as the square. The land rises to the post office behind. */
    private static void ground(Sculpt s) {
        Mix stones = Mix.patches(Blocks.STONE_BRICKS, 3, Blocks.COBBLESTONE, 2, Blocks.ANDESITE, 1, Blocks.STONE_BRICKS, 2, Blocks.MOSSY_COBBLESTONE, 1);
        for (int k = -4; k <= DEEP + 1; k++) {
            for (int u = -HALF - 1; u <= HALF + 1; u++) {
                // The square's own lamp stands in the strip.
                if (k >= -2) s.clear(x(k), F + 1, z(u), x(k), F + 12, z(u));
                if (!s.v.isFull(x(k), F, z(u))) s.box(x(k), F - 1, z(u), x(k), F, z(u), Lodge.FOOT);
                if (k < 0 && (Wilds.soil(s.v.at(x(k), F, z(u))) || s.v.at(x(k), F, z(u)).is(Blocks.ROOTED_DIRT) || Math.abs(u) <= HALF)) s.set(x(k), F, z(u), stones);
            }
        }
    }

    /** Blade: a hearth in the back wall, and a chimney that smokes over the roof. */
    private static void forge(Sculpt s, int c) {
        s.box(x(DEEP), F + 1, z(c - 1), x(DEEP), EAVE, z(c + 1), Blocks.BRICKS);
        s.box(x(DEEP), EAVE + 1, z(c), x(DEEP), EAVE + 5, z(c), Blocks.BRICKS);
        s.set(x(DEEP), EAVE + 6, z(c), Blocks.CAMPFIRE);
        s.set(x(DEEP), F + 1, z(c), Blocks.MAGMA_BLOCK);
        s.set(x(DEEP), F + 2, z(c), Blocks.IRON_BARS);
        s.set(x(DEEP), F + 3, z(c), Blocks.IRON_BARS);
        s.set(x(DEEP - 1), F + 1, z(c - 1), Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, OUT).setValue(BlockStateProperties.LIT, true));
        s.set(x(DEEP - 1), F + 1, z(c + 1), facing(Blocks.ANVIL, RIGHT));
        s.set(x(1), F + 2, z(c - 1), Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
    }

    /** Revolver: a stall at a fair. Straw to shoot into, bottles on the counter, and the awning. */
    private static void shooting(Sculpt s, int c, boolean before) {
        for (int u = c - 1; u <= c + 1; u++) {
            s.set(x(DEEP), F + 1, z(u), Blocks.HAY_BLOCK);
            s.set(x(DEEP), F + 2, z(u), u == c ? Blocks.TARGET : Blocks.HAY_BLOCK);
            s.set(x(DEEP), F + 3, z(u), u == c ? Blocks.HAY_BLOCK : Blocks.TARGET);
            s.set(x(DEEP), F + 4, z(u), Blocks.HAY_BLOCK);
            // Red and white, whatever the weather.
            boolean red = Math.floorMod(u - c, 2) == 0 || before && u == c - 1;
            s.set(x(0), EAVE, z(u), red ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
        s.set(x(1), F + 2, z(c - 1), Blocks.GREEN_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3));
        s.set(x(1), F + 2, z(c + 1), Blocks.BROWN_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2));
        s.set(x(DEEP - 1), F + 1, z(c + 1), Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** Wand: books up the back wall round a purple pane. */
    private static void library(Sculpt s, int c) {
        for (int u = c - 1; u <= c + 1; u++) {
            for (int y = F + 1; y <= F + 4; y++) s.set(x(DEEP), y, z(u), u == c && (y == F + 2 || y == F + 3) ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState() : y == F + 2 ? facing(Blocks.CHISELED_BOOKSHELF, OUT) : Blocks.BOOKSHELF.defaultBlockState());
        }
        s.set(x(DEEP - 1), F + 1, z(c + 1), Blocks.ENCHANTING_TABLE);
        s.set(x(DEEP - 1), F + 1, z(c - 1), Blocks.AMETHYST_BLOCK);
        s.set(x(DEEP - 1), F + 2, z(c - 1), Blocks.AMETHYST_CLUSTER);
        s.set(x(1), F + 2, z(c + 1), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        s.set(x(0), EAVE, z(HALF), Lodge.POST.setValue(RotatedPillarBlock.AXIS, LEFT.getAxis()));
    }
}
