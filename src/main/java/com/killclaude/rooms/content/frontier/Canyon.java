package com.killclaude.rooms.content.frontier;

import com.killclaude.combat.Move;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;

/**
 * What stands in the Long Hall (README §2, §3): the trestle that carries the line across it forty blocks up, the stair tower up to it,
 * the two tunnel mouths, and the Landing, a fin that sticks out of the east wall further in.
 *
 * <p>The line behind the Rim is staked out and not dug: the west tunnel is boarded up after a few blocks. So the trestle is reached
 * by the stairs, and it is the view of the layer. The Landing is a Leap away from it, and that is a secret.
 */
final class Canyon {
    private Canyon() {}

    /** The deck's block, its middle line and how far it runs. */
    static final int DECK = Frontier.YARD + 40, Z = -140, WEST = -18, EAST = 62;
    private static final int FLOOR = Frontier.YARD;
    /** The stair tower, south of the deck: its first and last column. */
    private static final int STAIR_X = 7, STAIR_END = STAIR_X + 9;

    /** Whether nothing else may grow or stand here. */
    static boolean near(int x, int z) {
        return x >= WEST && x <= EAST && z >= Z - 4 && z <= Z + 8;
    }

    static void build(Site site, Sculpt s) {
        // The two mouths, cut into whatever rock is there.
        s.carve(Sdf.box(WEST, DECK + 1, Z - 2, EAST + 1, DECK + 5, Z + 3));
        for (int x = WEST; x <= EAST; x++) for (int z = Z - 2; z <= Z + 2; z++) {
            boolean open = s.v.isAir(x, DECK, z);
            if (open) s.set(x, DECK, z, Math.floorMod(x, 2) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
            else s.set(x, DECK, z, Mesa.BALLAST);
            if (Math.abs(z - Z) == 1) s.set(x, DECK + 1, z, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST));
        }
        // Bents: two legs and their braces, every ten blocks, and none in the road.
        for (int x = WEST + 4; x <= EAST - 4; x += 10) {
            if (x > 16 && x < 28) continue;
            for (int z : new int[] {Z - 2, Z + 2}) for (int y = DECK - 1; y > FLOOR && s.v.isAir(x, y, z); y--) s.set(x, y, z, Blocks.STRIPPED_SPRUCE_LOG);
            for (int y = DECK - 4; y > FLOOR + 4; y -= 9) for (int z = Z - 1; z <= Z + 1; z++) if (s.v.isAir(x, y, z)) s.set(x, y, z, Blocks.SPRUCE_FENCE);
        }
        // The west tunnel is shut eight blocks in. The east one ends in a room where the diggers left their things.
        s.box(WEST, DECK + 1, Z - 2, WEST, DECK + 4, Z + 2, Blocks.SPRUCE_PLANKS);
        s.sign(WEST + 1, DECK + 1, Z, Direction.EAST, "killclaude.sign.frontier.closed", 3);
        s.set(WEST + 1, DECK + 4, Z, Blocks.OCHRE_FROGLIGHT);
        s.box(EAST - 6, DECK, Z - 3, EAST, DECK, Z + 3, Mesa.EARTH);
        s.carve(Sdf.box(EAST - 6, DECK + 1, Z - 3, EAST + 1, DECK + 5, Z + 4));
        s.set(EAST - 3, DECK + 5, Z, Blocks.OCHRE_FROGLIGHT);
        s.set(EAST, DECK + 1, Z - 3, Sculpt.facing(Blocks.BARREL, Direction.UP));
        s.set(EAST, DECK + 1, Z + 3, Blocks.LANTERN);
        site.lootChest("chest_tunnel", EAST - 3, DECK + 1, Z, Direction.WEST, Site.Reach.HIDDEN);
        stairs(s);
        landing(site, s);
        site.camera("trestle", 20, FLOOR + 4, -100, 22, DECK - 4, Z).camera("from_trestle", 22, DECK + 3, Z, 12, FLOOR, -60)
                .camera("landing", 22, DECK + 3, Z - 2, 33, DECK, -162).camera("stair_tower", STAIR_X - 8, FLOOR + 3, Z + 16, STAIR_X + 5, FLOOR + 20, Z + 5);
    }

    /** Five flights, there and back, in a frame of four posts. The lane next to the deck is the one that arrives. */
    private static void stairs(Sculpt s) {
        int near = Z + 3, far = Z + 6;
        for (int x : new int[] {STAIR_X - 1, STAIR_END + 1}) for (int z : new int[] {near, far}) s.box(x, FLOOR + 1, z, x, DECK + 1, z, Blocks.STRIPPED_SPRUCE_LOG);
        for (int flight = 0; flight < 5; flight++) {
            int y = FLOOR + 1 + flight * 8;
            boolean east = flight % 2 == 0;
            if (east) s.flight(STAIR_X + 1, y, near, Direction.EAST, 2, 8, Blocks.SPRUCE_STAIRS, Mesa.PLANKS);
            else s.flight(STAIR_END - 1, y, far, Direction.WEST, 2, 8, Blocks.SPRUCE_STAIRS, Mesa.PLANKS);
            int land = east ? STAIR_END : STAIR_X, top = y + 7;
            s.box(land, top, near, land, top, far, Blocks.SPRUCE_PLANKS);
            s.clear(land, top + 1, near, land, top + 4, far);
            // A rail on the outside of each landing.
            for (int z = near; z <= far; z++) s.set(land + (east ? 1 : -1), top + 1, z, Blocks.SPRUCE_FENCE);
        }
        // From the last landing onto the deck.
        s.clear(STAIR_END - 1, DECK + 1, Z + 2, STAIR_END, DECK + 3, near);
    }

    /** A fin out of the east wall, its top a block lower than the deck and seventeen from it. */
    private static void landing(Site site, Sculpt s) {
        int top = DECK - 1, z0 = Z - 25, z1 = Z - 20;
        s.fill(Sdf.rounded(30, FLOOR - 4, z0, 50, top + 0.9, z1 + 1, 1.5), Mesa.ROCK);
        s.clear(30, top + 1, z0, 50, top + 6, z1);
        s.box(31, top, z0 + 1, 36, top, z1 - 1, Mesa.ROCK);
        s.set(31, top + 1, z0 + 1, Blocks.LANTERN);
        s.set(36, top + 1, z1 - 1, Blocks.LANTERN);
        site.secret("landing", 33, top + 1, Z - 22, Direction.SOUTH, Move.LEAP);
    }
}
