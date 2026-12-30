package com.killclaude.rooms.content.frontier.built.few_shot;

import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.Mesa;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Few-Shot's hall (README §5a): a long room behind a front on Main Street, painted in fairground colours. You stand at the
 * counter in the west and shoot east. Every target is tin.
 */
public final class Gallery {
    private Gallery() {}

    private static final int F = Frontier.FLOOR;
    /** The hall, outside: from the street's east side back to the far wall. */
    public static final int X0 = 7, X1 = 62, Z0 = 76, Z1 = 100, HIGH = 13;
    /** Where the shooters stand, behind the counter, and the nearest and farthest that a target can be. */
    public static final int COUNTER = 22, NEAR = 30, FAR = 58;
    private static final Block[] STRIPES = {Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE};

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
        // The counter, and the back wall that stops what misses.
        s.box(COUNTER + 1, F + 1, Z0 + 1, COUNTER + 1, F + 1, Z1 - 1, Blocks.STRIPPED_SPRUCE_WOOD);
        s.box(X1 - 1, F + 1, Z0 + 1, X1 - 1, F + HIGH - 1, Z1 - 1, Blocks.BLUE_TERRACOTTA);
        for (int x = COUNTER + 6; x < X1; x += 8) for (int z : new int[] {Z0 + 1, Z1 - 1}) s.set(x, F + 6, z, Blocks.SEA_LANTERN);
        for (int x = X0 + 4; x < X1; x += 6) s.set(x, F + HIGH, 88, Blocks.SEA_LANTERN);
        // Light where the targets are: a tin target in the dark is nobody's fault but ours.
        for (int x = COUNTER + 4; x < X1; x += 4) for (int z : new int[] {Z0 + 1, Z1 - 1}) for (int y : new int[] {F + 2, F + 9}) s.set(x, y, z, Blocks.SEA_LANTERN);
        for (int x = COUNTER + 4; x < X1; x += 4) for (int z = Z0 + 4; z < Z1; z += 4) s.set(x, F + HIGH, z, Blocks.SEA_LANTERN);
        // What Few-Shot stands its targets on: a fence for the cans, a rail for the Barker, and the street painted on the far wall.
        s.box((int) FewShot.CANS_X, F + 1, Z0 + 2, (int) FewShot.CANS_X, F + 1, Z1 - 2, Blocks.SPRUCE_FENCE);
        s.box((int) FewShot.BARKER_X, F, Z0 + 2, (int) FewShot.BARKER_X, F, Z1 - 2, Blocks.POLISHED_DEEPSLATE);
        s.box(X1 - 1, F + 1, Z0 + 1, X1 - 1, F + 9, Z1 - 1, Blocks.YELLOW_TERRACOTTA);
        s.box(X1 - 1, F + 3, Z0 + 1, X1 - 1, F + 3, Z1 - 1, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(X1 - 1, F + 10, Z0 + 1, X1 - 1, F + HIGH - 1, Z1 - 1, Blocks.BLACK_CONCRETE);
        for (double[] slot : FewShot.SLOTS) {
            int z = (int) Math.floor(slot[0]), y = (int) Math.floor(slot[1]);
            boolean door = slot[1] < F + 2;
            if (door) s.box(X1 - 1, F + 1, z - 1, X1 - 1, F + 2, z, Blocks.DARK_OAK_PLANKS);
            else s.box(X1 - 1, y, z, X1 - 1, y + 1, z, Blocks.GRAY_STAINED_GLASS);
        }
    }
}
