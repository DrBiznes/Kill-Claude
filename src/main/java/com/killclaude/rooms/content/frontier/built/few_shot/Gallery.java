package com.killclaude.rooms.content.frontier.built.few_shot;

import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.Mesa;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Few-Shot's hall (README §5a): a long room behind a front on Main Street, painted in fairground colours. You stand at the
 * counter in the west and shoot east, through a striped proscenium with a row of bulbs, at a stage whose set changes with the
 * round ({@link Sets}). Every target is tin.
 */
public final class Gallery {
    private Gallery() {}

    private static final int F = Frontier.FLOOR;
    /** The hall, outside: from the street's east side back to the far wall. */
    public static final int X0 = 7, X1 = 62, Z0 = 76, Z1 = 100, HIGH = 13;
    /** Where the shooters stand, behind the counter, and the nearest and farthest that a target can be. */
    public static final int COUNTER = 22, NEAR = 30, FAR = 58;
    /** The arch the stage is seen through, and the board over it. */
    public static final int ARCH = 36;
    /** Light blocks are left out of pictures taken without a game, which would draw each as a black cube. */
    static final boolean LIGHTS = System.getProperty("killclaude.views.level", "").isEmpty();
    private static final Block[] STRIPES = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE};
    private static final Block[] PRIZES = {Blocks.PINK_WOOL, Blocks.JACK_O_LANTERN, Blocks.YELLOW_WOOL, Blocks.CAKE, Blocks.LIGHT_BLUE_WOOL, Blocks.MELON, Blocks.LIME_WOOL, Blocks.HAY_BLOCK};

    public static void build(Site site, Sculpt s) {
        s.box(X0, F, Z0, X1, F, Z1, Mesa.PLANKS);
        s.box(X0, F + 1, Z0, X1, F + HIGH, Z1, Blocks.SPRUCE_PLANKS);
        s.clear(X0 + 1, F + 1, Z0 + 1, X1 - 1, F + HIGH - 1, Z1 - 1);
        s.box(X0, F + HIGH, Z0, X1, F + HIGH, Z1, Blocks.DARK_OAK_PLANKS);
        // The front: stripes, a wide way in, and a face twice as tall as the hall.
        for (int z = Z0; z <= Z1; z++) {
            int edge = Math.min(z - Z0, Z1 - z), top = F + HIGH + 3 + (edge > 6 ? 3 : edge > 2 ? 1 : 0);
            for (int y = F + 1; y <= top; y++) s.set(X0, y, z, STRIPES[Math.floorMod(z / 2, 2)]);
            s.set(X0 - 1, top, z, Sculpt.stairs(Blocks.MANGROVE_STAIRS, Direction.EAST, true));
        }
        s.clear(X0, F + 1, 86, X0, F + 4, 90);
        s.box(5, F, Z0, 6, F, Z1, Mesa.PLANKS);
        s.box(5, F + 5, Z0, 6, F + 5, Z1, Sculpt.slab(Blocks.MANGROVE_SLAB, false));
        for (int z = Z0; z <= Z1; z += 6) s.box(5, F + 1, z, 5, F + 4, z, Blocks.SPRUCE_FENCE);

        // Inside, this side of the arch: boards to the hip in the front's stripes, a red runner to the counter, beams with lamps.
        BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true);
        for (int x = X0 + 1; x < ARCH; x++) for (int z : new int[] {Z0 + 1, Z1 - 1}) {
            for (int y = F + 1; y <= F + 2; y++) s.set(x, y, z, STRIPES[Math.floorMod(x / 2, 2)]);
            s.set(x, F + 3, z, Blocks.STRIPPED_DARK_OAK_WOOD);
        }
        s.box(X0 + 1, F, 87, COUNTER, F, 89, Blocks.RED_WOOL);
        for (int x = X0 + 3; x < ARCH; x += 5) {
            s.box(x, F + HIGH - 1, Z0 + 1, x, F + HIGH - 1, Z1 - 1, Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            if (x < COUNTER) for (int z : new int[] {81, 89, 95}) {
                s.set(x, F + HIGH - 2, z, Blocks.CHAIN);
                s.set(x, F + HIGH - 3, z, lamp);
            }
        }
        // Pennants under the roof, in the colours of the prizes.
        Block[] pennants = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.WHITE_WOOL};
        for (int z = Z0 + 1; z < Z1; z++) for (int x : new int[] {X0 + 3, X0 + 8, X0 + 18, X0 + 23}) {
            if ((z - Z0) % 2 == 0) s.set(x, F + HIGH - 2, z, pennants[Math.floorMod((z - Z0) / 2 + x, pennants.length)]);
        }
        // Prizes nobody has ever won, on shelves along both walls, high enough to leave the wool's case and the door alone.
        for (int z : new int[] {Z0 + 1, Z1 - 1}) for (int y : new int[] {F + 5, F + 8}) {
            s.box(X0 + 3, y, z, COUNTER - 2, y, z, Sculpt.slab(Blocks.DARK_OAK_SLAB, true));
            for (int x = X0 + 3; x <= COUNTER - 2; x++) if ((x + y) % 2 == 0) s.set(x, y + 1, z, PRIZES[Math.floorMod(x * 3 + y + z, PRIZES.length)]);
        }
        // The counter, with a top to lean on, and the chains the guns hang from.
        s.box(COUNTER + 1, F + 1, Z0 + 1, COUNTER + 1, F + 1, Z1 - 1, Blocks.STRIPPED_SPRUCE_WOOD);
        for (int z = Z0 + 2; z < Z1; z += 5) s.box(COUNTER, F + 6, z, COUNTER, F + HIGH - 1, z, Blocks.CHAIN);
        // The pit between counter and stage is dark, so that the stage is the bright thing.
        for (int x = COUNTER + 3; x < ARCH; x++) {
            for (int z : new int[] {Z0 + 1, Z1 - 1}) s.box(x, F + 4, z, x, F + HIGH - 1, z, Blocks.DARK_OAK_PLANKS);
            s.box(x, F, Z0 + 1, x, F, Z1 - 1, Blocks.DARK_OAK_PLANKS);
        }
        // In the pit, out of the way of every shot: hay and barrels along both walls.
        for (int x = COUNTER + 4; x < ARCH - 1; x += 4) for (int z : new int[] {Z0 + 2, Z1 - 2}) {
            s.set(x, F + 1, z, x % 8 == 2 ? Blocks.BARREL : Blocks.HAY_BLOCK);
            if (x % 8 == 6) s.set(x + 1, F + 1, z, Blocks.BARREL);
        }
        // The arch: striped posts, red curtains drawn back, and over them a board for the scores between rows of bulbs.
        for (int y = F + 1; y <= F + HIGH - 1; y++) {
            for (int z : new int[] {Z0 + 1, Z0 + 2, Z1 - 2, Z1 - 1}) s.set(ARCH, y, z, STRIPES[Math.floorMod(y, 2)]);
            if (y <= F + 9) for (int z : new int[] {Z0 + 3, Z1 - 3}) s.set(ARCH, y, z, Blocks.RED_WOOL);
        }
        for (int z = Z0 + 1; z < Z1; z++) {
            boolean board = z >= 82 && z <= 94;
            for (int y = F + 10; y <= F + HIGH - 1; y++) s.set(ARCH, y, z, board ? Blocks.BLACK_CONCRETE : STRIPES[Math.floorMod(z / 2, 2)]);
            if (z > Z0 + 3 && z < Z1 - 3) s.set(ARCH, F + 9, z, (z - Z0) % 2 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.RED_WOOL);
        }
        for (int z : new int[] {Z0 + 4, Z1 - 4}) s.box(ARCH, F + 7, z, ARCH, F + 8, z, Blocks.RED_WOOL);
        // Light nobody sees, where the lamps don't reach.
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13);
        if (LIGHTS) for (int x = X0 + 4; x < ARCH; x += 5) for (int z = Z0 + 4; z < Z1; z += 8) s.set(x, F + 5, z, light);

        Sets.build(site, s);
        site.camera("few_shot_counter", COUNTER - 1.5, F + 2.6, 88.5, 60, F + 5, 88.5);
        site.camera("few_shot_hall", X0 + 2.5, F + 5, 96.5, ARCH, F + 4, 82);
        site.camera("few_shot_stage", 30.5, F + 4, 88.5, 60, F + 4, 88.5);
    }
}
