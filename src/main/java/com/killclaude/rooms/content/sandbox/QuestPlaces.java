package com.killclaude.rooms.content.sandbox;

import static com.killclaude.rooms.content.sandbox.Sandbox.BEACH;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Where the two Subagent quests of The Sandbox are played (docs/SUBAGENTS.md §4). The quests know these places only by their marks:
 * {@code subagent/quest/RocketQuest} and {@code BlackHoleQuest} say which mark is what. The loose things are theirs.
 */
final class QuestPlaces {
    private QuestPlaces() {}

    /** The hinge of the seesaw. The plank lies along x: the block is dropped on its west half and the rocket flies east. */
    private static final int RX = 62, RZ = 92;
    /** The middle of the Black Hole's pit, and the ground round it. */
    private static final int HX = 24, HZ = -107, FLOOR = BEACH + 4;

    /** Flat ground for both, after the dunes are laid. */
    static void ground(Land land) {
        land.road(5, 5, new double[][] {{RX, RZ, BEACH}, {RX + 20, RZ, BEACH}});
        land.plot(RX, RZ, 9, BEACH, 5);
        // A hollow in the long dune behind the castle, and a way into it from the north door.
        land.road(2.6, 4, new double[][] {{8, -104, FLOOR}, {HX - 7, -106, FLOOR}});
        land.plot(HX, HZ, 9, FLOOR, 6);
    }

    static void build(Site site, Sculpt s) {
        launcher(site, s);
        hole(site, s);
    }

    private static void launcher(Site site, Sculpt s) {
        int feet = BEACH + 1;
        s.clear(RX - 9, feet, RZ - 6, RX + 22, feet + 7, RZ + 6);
        // A low stone under the hinge. It may not reach the plank: whatever touches it there holds it level.
        s.set(RX, feet, RZ, Blocks.CUT_SANDSTONE_SLAB.defaultBlockState());
        s.box(RX - 3, feet + 1, RZ, RX + 3, feet + 1, RZ, Blocks.BIRCH_SLAB.defaultBlockState());
        site.body(new Site.Body("rocket_plank", new BlockPos(RX - 3, feet + 1, RZ), new BlockPos(RX + 3, feet + 1, RZ), 3.5, null, new BlockPos(RX, feet + 1, RZ), Direction.Axis.Z));

        // The deck beside the half that is up: top slabs, so that the plank never touches it. Its stripes say how far.
        BlockState[] stripes = {slab(Blocks.RED_SANDSTONE_SLAB), slab(Blocks.SMOOTH_QUARTZ_SLAB), slab(Blocks.ACACIA_SLAB)};
        for (int x = RX - 6; x <= RX - 1; x++) for (int z = RZ + 1; z <= RZ + 4; z++) {
            s.set(x, feet + 2, z, x >= RX - 3 ? stripes[x - (RX - 3)] : slab(Blocks.BIRCH_SLAB));
        }
        for (int[] post : new int[][] {{RX - 6, RZ + 4}, {RX - 1, RZ + 4}, {RX - 6, RZ + 1}}) s.box(post[0], feet, post[1], post[0], feet + 1, post[1], Blocks.STRIPPED_ACACIA_LOG);
        // Two steps up to it.
        s.box(RX - 8, feet, RZ + 2, RX - 8, feet, RZ + 3, Blocks.CUT_SANDSTONE);
        s.box(RX - 7, feet, RZ + 2, RX - 7, feet + 1, RZ + 3, Blocks.CUT_SANDSTONE);
        // A rail beyond the plank: what is shoved too hard comes down on it all the same.
        BlockState rail = Blocks.ACACIA_FENCE.defaultBlockState().setValue(FenceBlock.EAST, true).setValue(FenceBlock.WEST, true);
        s.box(RX - 6, feet + 2, RZ - 1, RX - 1, feet + 2, RZ - 1, rail);
        s.box(RX - 6, feet, RZ - 1, RX - 6, feet + 1, RZ - 1, Blocks.ACACIA_FENCE);

        // Three rings in the sand, one for each stripe. The white one in the middle is the target.
        ring(s, RX + 9, RZ, Blocks.RED_SANDSTONE, Blocks.ACACIA_PLANKS, 1.6);
        ring(s, RX + 14, RZ, Blocks.WHITE_CONCRETE, Blocks.RED_CONCRETE, 2.4);
        ring(s, RX + 19, RZ, Blocks.RED_SANDSTONE, Blocks.ACACIA_PLANKS, 1.6);
        s.box(RX + 14, feet, RZ - 3, RX + 14, feet + 3, RZ - 3, Blocks.ACACIA_FENCE);
        s.box(RX + 14, feet + 3, RZ - 2, RX + 14, feet + 3, RZ - 1, Blocks.RED_WOOL);

        BlockPos reset = new BlockPos(RX - 4, feet, RZ - 3);
        s.set(reset.getX(), reset.getY(), reset.getZ(), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        site.quest("rocket", new BlockPos(RX, feet, RZ - 4), new BlockPos(RX, feet + 1, RZ), new BlockPos(RX - 5, feet + 3, RZ + 3),
                new BlockPos(RX + 3, feet + 2, RZ), new BlockPos(RX + 14, feet, RZ), reset);
        site.camera("quest_rocket", RX - 8, BEACH + 10, RZ - 13, RX + 4, BEACH + 1, RZ + 1);
        site.camera("quest_rocket_range", RX - 7, BEACH + 8, RZ + 9, RX + 9, BEACH, RZ - 1);
    }

    private static BlockState slab(net.minecraft.world.level.block.Block of) {
        return of.defaultBlockState().setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP);
    }

    private static void ring(Sculpt s, int cx, int cz, net.minecraft.world.level.block.Block outer, net.minecraft.world.level.block.Block inner, double r) {
        for (int x = cx - 3; x <= cx + 3; x++) for (int z = cz - 3; z <= cz + 3; z++) {
            double d = Math.hypot(x - cx, z - cz);
            if (d <= r) s.set(x, BEACH, z, (d < 0.5 || d > r - 1 ? outer : inner).defaultBlockState());
        }
    }

    private static void hole(Site site, Sculpt s) {
        int feet = FLOOR + 1;
        s.clear(HX - 9, feet, HZ - 9, HX + 9, feet + 7, HZ + 9);
        // A step down, so nobody is ever stuck in it. Its corners are cut.
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            boolean pit = Math.abs(dx) <= 2 && Math.abs(dz) <= 2 && Math.abs(dx) + Math.abs(dz) < 4;
            double d = Math.hypot(dx, dz);
            if (pit) {
                s.set(HX + dx, FLOOR, HZ + dz, Sculpt.AIR);
                s.set(HX + dx, FLOOR - 1, HZ + dz, (d < 1.5 ? Blocks.BLACK_CONCRETE : Blocks.BLACK_TERRACOTTA).defaultBlockState());
            } else if (d < 4.2) {
                s.set(HX + dx, FLOOR, HZ + dz, (d < 3.3 ? Blocks.PURPLE_TERRACOTTA : Blocks.MAGENTA_TERRACOTTA).defaultBlockState());
            }
        }
        BlockPos reset = new BlockPos(HX - 3, feet, HZ + 7);
        s.set(reset.getX(), reset.getY(), reset.getZ(), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        int[][] marbles = {{-7, -3}, {-6, 4}, {-3, -7}, {3, -7}, {7, -3}, {6, 4}};
        BlockPos[] marks = new BlockPos[marbles.length + 2];
        marks[0] = new BlockPos(HX, FLOOR, HZ);
        for (int i = 0; i < marbles.length; i++) marks[i + 1] = new BlockPos(HX + marbles[i][0], feet, HZ + marbles[i][1]);
        marks[marbles.length + 1] = reset;
        site.quest("black_hole", new BlockPos(HX, feet, HZ + 6), marks);
        site.camera("quest_black_hole", HX + 12, FLOOR + 14, HZ + 15, HX, FLOOR, HZ - 1);
        site.camera("quest_black_hole_near", HX - 5, feet + 2.5, HZ + 10, HX, FLOOR, HZ - 2);
    }
}
