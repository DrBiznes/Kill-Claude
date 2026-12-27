package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The big red bridge to the lighthouse (docs/HUB.md §2), between the plots {@code red_bridge_north} and {@code red_bridge_south}: two
 * towers, a cable over each side and a deck that hangs from it. It runs a little east of south, so each slice of it along z is
 * moved over by a bit. There is a bay in the middle for the Claude who believes that he is the bridge.
 *
 * <p>The mail tube to the lighthouse crosses over its south end, which is why the towers are no higher and the south one stands in the strait.
 */
final class HubRedBridge {
    private HubRedBridge() {}

    private static final int NORTH = 77, SOUTH = 103;
    /** The first slice of each tower. They are two thick. */
    private static final int TOWER_N = 79, TOWER_S = 93, TOP = 131;
    /** Where the cables go into the ground. */
    private static final int ANCHOR_N = 71, ANCHOR_S = 107;
    /** From the middle of the deck to its rail, and to the cable above it. */
    private static final int RAIL = 3, CABLE = 4;
    private static final Block RED = Blocks.RED_CONCRETE, DARK = Blocks.RED_TERRACOTTA;

    private static int middle(int z) {
        return (int) Math.round(84 + 9 * (z - 76) / 28.0);
    }

    /** What you walk on, to half a block: down two from north to south, with a little rise on the way. */
    private static double deck(int z) {
        double t = Math.max(0, Math.min(1, (z - NORTH) / (double) (SOUTH - NORTH)));
        return Math.round((Homestead.YARD - 2 * t + 1.3 * Math.sin(Math.PI * t)) * 2) / 2.0;
    }

    /** The cable: from the ground over both towers and back into the ground, sagging between them. */
    private static double cable(int z) {
        if (z < TOWER_N) return line(z, ANCHOR_N, Homestead.YARD + 1, TOWER_N, TOP, 1);
        if (z > TOWER_S + 1) return line(z, TOWER_S + 1, TOP, ANCHOR_S, Homestead.YARD - 1, 1.6);
        return line(z, TOWER_N + 1, TOP, TOWER_S, TOP, 6.5);
    }

    private static double line(double z, double z0, double y0, double z1, double y1, double sag) {
        double t = Math.max(0, Math.min(1, (z - z0) / (z1 - z0)));
        return y0 + (y1 - y0) * t - sag * 4 * t * (1 - t);
    }

    static void build(Site site, Land land, boolean before) {
        Sculpt s = site.sculpt;
        // The boardwalk that stood in for it.
        for (int x = 78; x <= 100; x++) for (int z = NORTH; z <= SOUTH; z++) if (land.water(x, z) != Land.NONE) s.clear(x, Homestead.SEA + 1, z, x, YARD_CLEAR, z);
        for (int z = NORTH; z <= SOUTH; z++) slice(s, z, before);
        for (int z : new int[] {TOWER_N, TOWER_S}) tower(s, z);
        for (int z = ANCHOR_N; z <= ANCHOR_S; z++) for (int side : new int[] {-CABLE, CABLE}) rope(s, z, side, before);
        for (int side : new int[] {-CABLE, CABLE}) {
            anchor(s, middle(ANCHOR_N) + side, ANCHOR_N);
            anchor(s, middle(ANCHOR_S) + side, ANCHOR_S);
        }
        bay(site, s);
        s.sign(middle(NORTH) - RAIL - 1, Homestead.YARD + 1, NORTH - 1, Direction.NORTH, HubOldTown.SIGN + "bridge", 4);
        s.sign(middle(SOUTH) + RAIL + 1, Homestead.YARD - 1, SOUTH + 1, Direction.SOUTH, HubOldTown.SIGN + "bridge.back", 4);
        Lodge.path(s, 81, 75.5, middle(NORTH) + 0.5, NORTH - 1, Homestead.YARD, 2);
        Lodge.path(s, middle(SOUTH) + 0.5, SOUTH + 1, 97.5, 108, Homestead.YARD - 2, 2);
        site.arrival("red_bridge", 83.5, Homestead.YARD + 1, 74.5, -18);
        Lodge.lawn(s, Homestead.plot("red_bridge_north"));
        Lodge.lawn(s, Homestead.plot("red_bridge_south"));
        site.camera("bridge_side", 118, 126, 84, 88, 122, 90).camera("bridge_on", 85, 123.5, 73, 91, 121, 100).camera("bridge_low", 72, 115, 96, 90, 122, 86).camera("bridge_far", 60, 124, 104, 92, 120, 86);
    }

    private static final int YARD_CLEAR = Homestead.YARD + 5;

    private static void slice(Sculpt s, int z, boolean before) {
        int mid = middle(z);
        double at = deck(z);
        int y = (int) Math.floor(at);
        boolean half = at > y;
        for (int dx = -RAIL; dx <= RAIL; dx++) {
            int x = mid + dx;
            s.clear(x, y + 1, z, x, y + 4, z);
            if (Math.abs(dx) == RAIL) {
                s.box(x, y - 1, z, x, y + (half ? 1 : 0), z, DARK);
                s.set(x, y + (half ? 2 : 1), z, Blocks.MANGROVE_FENCE);
                continue;
            }
            s.set(x, y, z, Blocks.MANGROVE_PLANKS);
            if (half) s.set(x, y + 1, z, slab(Blocks.MANGROVE_SLAB, false));
            // A beam under the boards now and then.
            if (z % 4 == 0 && s.v.isOpen(x, y - 1, z)) s.set(x, y - 1, z, DARK);
        }
        // A patch that is not quite the right red. After the win it is copper, and proud of it.
        if (z == 85 || z == 86) s.set(mid + 1, y, z, before ? Blocks.GRAY_CONCRETE : Blocks.WAXED_CUT_COPPER);
        if ((z == 85 || z == 86) && half) s.set(mid + 1, y + 1, z, slab(before ? Blocks.POLISHED_ANDESITE_SLAB : Blocks.WAXED_CUT_COPPER_SLAB, false));
    }

    private static void tower(Sculpt s, int z0) {
        for (int z = z0; z <= z0 + 1; z++) {
            // Both slices of a tower stand in line.
            int mid = middle(z0), deck = (int) Math.floor(deck(z0));
            for (int side : new int[] {-1, 1}) {
                for (int leg = CABLE; leg <= CABLE + 1; leg++) {
                    int x = mid + side * leg, y = TOP;
                    for (; y > 100 && (y > deck - 2 || s.v.isOpen(x, y, z)); y--) s.set(x, y, z, RED);
                    // The feet are stone, and wider than the legs.
                    for (int up = 0; up < 4 && y + up < deck - 2; up++) s.box(x - 1, y + up, z, x + 1, y + up, z, Blocks.STONE_BRICKS);
                }
                // It gets narrower twice on the way up.
                s.box(mid + side * (CABLE + 1), TOP - 3, z, mid + side * (CABLE + 1), TOP, z, Sculpt.AIR);
            }
            for (int y : new int[] {deck + 5, deck + 6, TOP - 1, TOP}) s.box(mid - CABLE + 1, y, z, mid + CABLE - 1, y, z, RED);
            s.box(mid - CABLE + 1, deck - 2, z, mid + CABLE - 1, deck - 2, z, RED);
            for (int side : new int[] {-1, 1}) {
                s.set(mid + side * (CABLE - 1), deck + 4, z, Sculpt.stairs(Blocks.RED_NETHER_BRICK_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, true));
                s.set(mid + side * (CABLE - 1), TOP - 2, z, Sculpt.stairs(Blocks.RED_NETHER_BRICK_STAIRS, side < 0 ? Direction.WEST : Direction.EAST, true));
            }
        }
    }

    private static void rope(Sculpt s, int z, int side, boolean before) {
        if (z == TOWER_N || z == TOWER_N + 1 || z == TOWER_S || z == TOWER_S + 1) return;
        int x = middle(z) + side;
        double here = cable(z), next = z < TOWER_N || z > (TOWER_N + TOWER_S) / 2 && z < TOWER_S ? cable(z + 1) : cable(z - 1);
        // Where it is steep a slice has more than one block of it.
        int low = (int) Math.floor(here * 2), high = Math.max(low, (int) Math.floor(next * 2) - 1);
        for (int y = Math.floorDiv(low, 2); y <= Math.floorDiv(high, 2); y++) {
            boolean bottom = low <= y * 2, top = high >= y * 2 + 1;
            if (!s.v.isOpen(x, y, z)) continue;
            s.set(x, y, z, bottom && top ? Blocks.RED_NETHER_BRICKS.defaultBlockState() : slab(Blocks.RED_NETHER_BRICK_SLAB, top));
        }
        // Hangers, down to the rail. In the first version one is missing, and later one is new.
        if (z < NORTH || z > SOUTH || z % 2 == 0) return;
        boolean odd = z == 89 && side < 0;
        int from = (int) Math.floor(deck(z)) + (deck(z) % 1 == 0 ? 0 : 1);
        s.set(x, from, z, DARK);
        if (odd && before) return;
        for (int y = Math.floorDiv(low, 2) - 1; y > from; y--) if (s.v.isAir(x, y, z)) s.set(x, y, z, odd ? Blocks.LIGHTNING_ROD.defaultBlockState() : Blocks.CHAIN.defaultBlockState());
    }

    private static void anchor(Sculpt s, int x, int z) {
        int y = s.top(x, z, Homestead.YARD + 2, Homestead.SEA - 4);
        s.box(x - 1, y - 1, z - 1, x + 1, y + 1, z + 1, Blocks.STONE_BRICKS);
        s.set(x, y + 2, z, slab(Blocks.STONE_BRICK_SLAB, false));
    }

    /** Beside the deck, out of everybody's way, with the best view of himself. */
    private static void bay(Site site, Sculpt s) {
        int z = 87, y = (int) Math.floor(deck(z)) + (deck(z) % 1 == 0 ? 0 : 1);
        int from = middle(z) + RAIL, to = from + 3;
        for (int dz = -1; dz <= 1; dz++) {
            for (int x = from; x <= to; x++) {
                boolean rim = x == to || dz != 0 && x > from;
                s.clear(x, y + 1, z + dz, x, y + 3, z + dz);
                s.set(x, y, z + dz, Blocks.MANGROVE_PLANKS);
                s.set(x, y - 1, z + dz, DARK);
                if (rim && (x == to || Math.abs(dz) == 1)) s.set(x, y + 1, z + dz, Blocks.MANGROVE_FENCE);
            }
        }
        s.set(to, y + 2, z - 1, Blocks.LANTERN);
        site.labels.put("bridge", Site.mid(from + 1, y + 1, z));
    }
}
