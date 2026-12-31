package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The kit bays (docs/HUB.md §2b): three open bays in the west wing of the gatehouse ({@link HubGatehouse}), one for each
 * starting kit, with whoever teaches it behind a counter that is open in the middle. Click any of them for the screen with all
 * three ({@code world/hub/kits}). What a kit is shows from the square: the forge smokes, the shooting stall has its awning, the
 * library a purple glow. From west to east: blade, revolver, wand. They look south, at the square.
 *
 * <p>In the wrong version the awning has two red stripes side by side.
 */
public final class HubKits {
    private HubKits() {}

    private static final int F = Homestead.LANDING + 1;
    /** The middle of each bay, its back wall's plane, its front wall's plane, and where its teacher stands. */
    private static final int[] BAY = {-22, -16, -10};
    private static final int BACK = 67, FRONT = 77, STAND = 74;
    /** Stalls with a teacher, in the order of {@code StartingSet}: blade, revolver, wand. */
    static final int STALLS = 3;

    /** Where you stand to pick: before the middle bay. The screen shuts when you walk off from here. */
    public static final Vec3 MIDDLE = new Vec3(BAY[1] + 0.5, F, FRONT + 1.5);
    /** One block from the bays towards whoever looks at them. */
    public static final Vec3 TOWARDS = new Vec3(0, 0, 1);

    /** Where the teacher of a kit stands, behind the counter. */
    public static Vec3 teacher(int i) {
        return new Vec3(BAY[i] + 0.5, F, STAND + 0.5);
    }

    /** Facing the square. */
    public static float teacherYaw(int i) {
        return Direction.SOUTH.toYRot();
    }

    /** What stands in the bays. The walls and roof round them are the gatehouse's. */
    static void furnish(Sculpt s, boolean before) {
        Block[] paving = {Blocks.POLISHED_DEEPSLATE, Blocks.PACKED_MUD, Blocks.PURPLE_TERRACOTTA};
        String[] names = {"blade", "revolver", "wand"};
        // Partitions between the bays, open to the front behind a rail.
        for (int x : new int[] {-19, -13}) {
            s.box(x, F, BACK + 1, x, F + 5, 72, Blocks.SPRUCE_PLANKS);
            s.box(x, F, 72, x, F + 5, 72, Town.TRIM);
            for (int z = 73; z < FRONT; z++) s.set(x, F, z, Blocks.SPRUCE_FENCE);
        }
        for (int i = 0; i < STALLS; i++) {
            int c = BAY[i];
            for (int x = c - 2; x <= c + 2; x++) for (int z = BACK + 1; z < FRONT; z++) s.set(x, F - 1, z, paving[i]);
            for (int x : new int[] {c - 2, c - 1, c + 1, c + 2}) s.set(x, F, FRONT - 1, slab(Blocks.SPRUCE_SLAB, true));
            for (int x : new int[] {c - 1, c + 1}) s.set(x, F + 5, 75, Lodge.HANGING);
            s.set(c, F + 5, BACK + 3, Lodge.HANGING);
            // On the pier to the left of the bay, under the string course.
            s.wallSign(c - 3, F + 2, FRONT + 2, Direction.SOUTH, "killclaude.hub." + (before ? "before." : "after.") + "sign." + names[i], 4);
        }
        forge(s, BAY[0]);
        shooting(s, BAY[1], before);
        library(s, BAY[2]);
    }

    /** Blade: a hearth in the back wall under a chimney that smokes over the roof, an anvil and a grindstone. */
    private static void forge(Sculpt s, int c) {
        s.box(c - 1, F, BACK, c + 1, F + 5, BACK, Blocks.BRICKS);
        s.box(c - 1, F, BACK - 1, c + 1, F + 2, BACK - 1, Blocks.BRICKS);
        s.set(c, F, BACK, Blocks.MAGMA_BLOCK);
        s.set(c, F + 1, BACK, Blocks.IRON_BARS);
        s.set(c, F + 2, BACK, Blocks.IRON_BARS);
        s.box(c, F + 3, BACK - 1, c, F + 13, BACK - 1, Blocks.BRICKS);
        s.set(c, F + 14, BACK - 1, Blocks.BRICK_WALL);
        s.set(c, F + 15, BACK - 1, Blocks.CAMPFIRE);
        s.set(c - 2, F, BACK + 1, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(BlockStateProperties.LIT, true));
        s.set(c - 2, F + 1, BACK + 1, Blocks.LANTERN);
        s.set(c + 2, F, BACK + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        s.set(c + 1, F, BACK + 2, facing(Blocks.ANVIL, Direction.EAST));
        s.set(c - 2, F + 1, FRONT - 1, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        // Blades on the rack.
        for (int x : new int[] {c - 2, c + 2}) {
            s.set(x, F + 3, BACK + 1, Blocks.CHAIN);
            s.set(x, F + 2, BACK + 1, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        }
    }

    /** Revolver: a stall at a fair. Straw to shoot into, bottles on the counter, and the awning. */
    private static void shooting(Sculpt s, int c, boolean before) {
        for (int x = c - 2; x <= c + 2; x++) {
            boolean odd = Math.floorMod(x - c, 2) != 0;
            s.set(x, F, BACK + 1, Blocks.HAY_BLOCK);
            s.set(x, F + 1, BACK + 1, odd ? Blocks.HAY_BLOCK : Blocks.TARGET);
            s.set(x, F + 2, BACK + 1, odd ? Blocks.TARGET : Blocks.HAY_BLOCK);
            if (Math.abs(x - c) < 2) s.set(x, F + 3, BACK + 1, Blocks.HAY_BLOCK);
        }
        // Red and white, whatever the weather: out over the front.
        for (int x = c - 2; x <= c + 2; x++) {
            boolean red = Math.floorMod(x - c, 2) == 0 || before && x == c - 1;
            s.set(x, F + 5, FRONT + 1, red ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
            s.set(x, F + 4, FRONT + 2, slab(red ? Blocks.MANGROVE_SLAB : Blocks.BIRCH_SLAB, true));
        }
        s.set(c - 2, F + 1, FRONT - 1, Blocks.GREEN_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3));
        s.set(c + 2, F + 1, FRONT - 1, Blocks.BROWN_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 2));
        s.set(c + 2, F, BACK + 3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(c - 2, F, BACK + 3, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** Wand: books up the back wall round a window of purple glass, and a table. */
    private static void library(Sculpt s, int c) {
        for (int x = c - 2; x <= c + 2; x++) {
            for (int y = F; y <= F + 4; y++) {
                boolean pane = x == c && y >= F + 1 && y <= F + 3;
                s.set(x, y, BACK + 1, pane ? Blocks.PURPLE_STAINED_GLASS.defaultBlockState() : y == F + 2 ? facing(Blocks.CHISELED_BOOKSHELF, Direction.SOUTH) : Blocks.BOOKSHELF.defaultBlockState());
            }
        }
        s.set(c, F + 2, BACK, Blocks.SHROOMLIGHT);
        s.set(c + 1, F, BACK + 3, Blocks.ENCHANTING_TABLE);
        s.set(c - 1, F, BACK + 3, Blocks.AMETHYST_BLOCK);
        s.set(c - 1, F + 1, BACK + 3, Blocks.AMETHYST_CLUSTER);
        s.set(c + 2, F + 1, FRONT - 1, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
    }
}
