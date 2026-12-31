package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.subagent.quest.SawbladeQuest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/**
 * The places of the two Subagent quests of The Frontier (docs/SUBAGENTS.md §4): the parcel on the store's walk, posts at the two
 * arches it goes through and at the camp, and the log pile with its cart at the foot of the Spires.
 */
final class Errands {
    private Errands() {}

    private static final int F = Frontier.FLOOR;
    /** The west block of the first wedge. Lanes are three apart, so the pile is fourteen wide. */
    static final int PILE_X = 150, PILE_Z = -56;

    /** Whether nothing else may grow or stand here. */
    static boolean near(int x, int z) {
        return x >= PILE_X - 6 && x <= PILE_X + 18 && z >= PILE_Z - 6 && z <= PILE_Z + 10;
    }

    static void build(Site site, Sculpt s, Land land) {
        delivery(site, s, land);
        sawblade(site, s, land);
    }

    private static void delivery(Site site, Sculpt s, Land land) {
        BlockPos home = new BlockPos(-5, F + 1, 118), parcel = new BlockPos(-6, F + 1, 119);
        s.set(parcel.getX(), parcel.getY(), parcel.getZ(), Blocks.DRIED_KELP_BLOCK);
        BlockPos south = arch(s, land, Rocks.LONERS.get(1)), west = arch(s, land, Rocks.LONERS.get(0));
        // The drop, in the gang's camp.
        int x = -65, z = 37, g = land.top(x, z);
        s.set(x, g, z, Blocks.RED_WOOL);
        flag(s, land, x, z - 2);
        site.quest("delivery", home, parcel, south, west, new BlockPos(x, g + 1, z));
        site.camera("quest_parcel", -1, F + 3, 114, -6, F + 1, 120).camera("quest_arch_south", -72, F + 4, 205, south.getX(), F + 6, south.getZ())
                .camera("quest_arch_west", -145, F + 4, 112, west.getX(), F + 6, west.getZ()).camera("quest_camp", -59, F + 5, 46, -67, F + 1, 38);
    }

    /** Red flags on both sides of each mouth of a fin's first arch. Returns its middle, on the ground. */
    private static BlockPos arch(Sculpt s, Land land, Rocks.Fin fin) {
        double[] at = fin.under(0);
        double length = fin.length(), ux = (fin.bx() - fin.ax()) / length, uz = (fin.bz() - fin.az()) / length;
        double wide = fin.arches().get(0).half() - 0.5;
        for (int along = -1; along <= 1; along += 2) for (int across = -1; across <= 1; across += 2) {
            flag(s, land, (int) Math.floor(at[0] + ux * wide * along - uz * 6 * across), (int) Math.floor(at[1] + uz * wide * along + ux * 6 * across));
        }
        int x = (int) Math.floor(at[0]), z = (int) Math.floor(at[1]);
        return new BlockPos(x, land.top(x, z) + 1, z);
    }

    private static void flag(Sculpt s, Land land, int x, int z) {
        int g = land.top(x, z);
        s.box(x, g + 1, z, x, g + 4, z, Blocks.SPRUCE_FENCE);
        s.set(x, g + 5, z, Blocks.RED_WOOL);
    }

    private static void sawblade(Site site, Sculpt s, Land land) {
        int g = land.top(PILE_X + 7, PILE_Z), x0 = PILE_X, x1 = PILE_X + 13, z = PILE_Z;
        for (int x = x0 - 5; x <= x1 + 4; x++) for (int dz = -5; dz <= 9; dz++) {
            s.box(x, g - 3, z + dz, x, g, z + dz, Mesa.EARTH);
            s.clear(x, g + 1, z + dz, x, g + 8, z + dz);
        }
        BlockPos[] wedges = new BlockPos[SawbladeQuest.LANES];
        // As the first load of some run has it, so that the place says what it is when nothing is wanted there.
        int[] high = SawbladeQuest.heights(0, 2);
        for (int lane = 0; lane < wedges.length; lane++) {
            int x = x0 + lane * 3;
            wedges[lane] = new BlockPos(x, g + 1, z);
            for (int a = 0; a <= 1; a++) {
                s.set(x + a, g + 1, z, SawbladeQuest.WEDGE);
                for (int up = 0; up < high[lane]; up++) s.set(x + a, g + 1 + up, z - 1, SawbladeQuest.LOG);
            }
        }
        // Stakes between the lanes.
        for (int x = x0 - 1; x <= x1 + 1; x += 3) s.box(x, g + 1, z - 1, x, g + 2, z - 1, Blocks.SPRUCE_FENCE);
        // The cart: an open bed with a board along its far side, ends, two wheels and its shafts.
        int bed = z + SawbladeQuest.CART;
        s.box(x0 - 1, g, bed, x1 + 1, g, bed, Blocks.DARK_OAK_PLANKS);
        s.box(x0 - 1, g + 1, bed + 1, x1 + 1, g + 1, bed + 1, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        for (int x : new int[] {x0 - 1, x1 + 1}) {
            s.box(x, g + 1, bed, x, g + 2, bed, Blocks.POLISHED_BLACKSTONE_WALL);
        }
        for (int dz = 2; dz <= 4; dz++) s.set(x1 + 1 + dz / 2, g + 1, bed + dz, Blocks.SPRUCE_FENCE);
        s.set(x0 - 2, g + 1, z - 1, Blocks.LANTERN);
        s.sign(x0 - 2, g + 1, z + 1, net.minecraft.core.Direction.SOUTH, "killclaude.sign.frontier.woodpile", 2);
        site.quest("sawblade", new BlockPos(x0 - 3, g + 1, bed), wedges);
        site.camera("quest_logs", x0 + 7, g + 7, z + 13, x0 + 7, g + 1, z - 1).camera("quest_logs_side", x0 - 8, g + 4, z + 7, x0 + 6, g + 1, z);
    }
}
