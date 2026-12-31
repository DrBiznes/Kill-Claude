package com.killclaude.rooms.content.cold_storage;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The places of the two Subagent quests of Cold Storage (docs/SUBAGENTS.md §4). The Dragon's marks are the stove by the cocoa hut and
 * then the four beacons in the order of the way; the Storm's are the sockets on the three mast heads.
 */
final class ColdQuests {
    private ColdQuests() {}

    /** The stove and the four beacons, x and z. The wind comes from the north, so each has its wall there. */
    private static final int[][] FIRES = {{-24, 107}, {-12, 108}, {9, 118}, {22, 111}, {48, 100}};
    /** Walls with nothing to light, where the way between two beacons is long. */
    private static final int[][] SHELTERS = {{7, 112}, {16, 113}, {35, 101}};

    static void build(Site site, Sculpt s, Land land) {
        dragon(site, s, land);
        storm(site, s);
    }

    // ---- Dragon --------------------------------------------------------------------------------------

    private static void dragon(Site site, Sculpt s, Land land) {
        List<BlockPos> marks = new ArrayList<>();
        for (int i = 0; i < FIRES.length; i++) {
            int x = FIRES[i][0], z = FIRES[i][1];
            windbreak(s, land, x, z);
            int y = land.top(x, z);
            s.set(x, y + 1, z - 1, Blocks.STONE_BRICKS);
            s.set(x, y + 2, z - 1, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, i == 0));
            marks.add(new BlockPos(x, y + 2, z - 1));
        }
        for (int[] at : SHELTERS) windbreak(s, land, at[0], at[1]);
        int x = -25, z = 103, y = land.top(x, z);
        s.set(x, y, z, Blocks.SPRUCE_PLANKS);
        s.clear(x, y + 1, z, x, y + 3, z);
        site.quest("dragon", new BlockPos(x, y + 1, z), marks.toArray(BlockPos[]::new));
    }

    /** A wall of boards five wide and three high two steps north of {@code (x, z)}, and boards on the ground where it is safe. */
    private static void windbreak(Sculpt s, Land land, int x, int z) {
        int y = land.top(x, z);
        for (int dx = -2; dx <= 2; dx++) {
            int at = x + dx;
            for (int dz = -1; dz <= 1; dz++) {
                int ground = Math.abs(dx) < 2 ? y : land.top(at, z + dz);
                if (Math.abs(dx) < 2) {
                    s.set(at, ground, z + dz, Blocks.SPRUCE_PLANKS);
                    s.clear(at, ground + 1, z + dz, at, ground + 3, z + dz);
                }
            }
            int low = Math.min(y, land.top(at, z - 2));
            s.box(at, low + 1, z - 2, at, y + 3, z - 2, Math.abs(dx) == 2 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
            s.set(at, y + 4, z - 2, Blocks.SNOW.defaultBlockState());
        }
    }

    // ---- Storm ---------------------------------------------------------------------------------------

    /**
     * The same way up each mast: a ladder to the first yard, a plank out to a post, its ladder to the second yard, a plank back and a
     * ladder to the mast head. The whaler leans to the south, so every ladder is on a mast's north side and steps into its wood.
     */
    private static void storm(Site site, Sculpt s) {
        List<BlockPos> sockets = new ArrayList<>();
        for (double[] mast : HarborTown.MASTS) sockets.add(mast(s, mast[0], mast[1]));
        // Where it sits: on the deck, where the gangway comes aboard.
        BlockPos home = new BlockPos(3, deck(s, 3, -55) + 1, -55);
        s.clear(home.getX(), home.getY(), home.getZ(), home.getX(), home.getY() + 2, home.getZ());
        site.quest("storm", home, sockets.toArray(BlockPos[]::new));
    }

    private static int deck(Sculpt s, int x, int z) {
        for (int y = 74; y > ColdStorage.LAKE; y--) if (s.v.at(x, y, z).is(Blocks.SPRUCE_PLANKS)) return y;
        throw new IllegalStateException("No deck at " + x + " " + z);
    }

    private static int height(double lx, double ly) {
        return (int) Math.floor(HarborTown.aboard(lx, ly, 0).y);
    }

    private static BlockPos mast(Sculpt s, double lx, double high) {
        int x = (int) Math.floor(HarborTown.aboard(lx, high * 0.55, 0).x);
        int middle = (int) Math.floor(HarborTown.aboard(lx, 9, 0).z);
        int deck = deck(s, x, middle - 3);
        int first = height(lx, high * 0.45), second = height(lx, high * 0.65), head = height(lx, high - 2);
        // Where the ladder is at each height: against the north face of the mast, and never back to the north on the way up.
        int[] ladder = new int[head + 3];
        int last = middle - 3;
        for (int y = deck + 1; y <= head + 2; y++) {
            for (int z = middle - 4; z <= middle + 8; z++) {
                if (!s.v.at(x, y, z).is(Blocks.STRIPPED_SPRUCE_LOG)) continue;
                last = Math.max(last, z - 1);
                break;
            }
            ladder[y] = last;
        }
        for (int y = deck + 1; y <= head + 1; y++) {
            boolean between = y > first + 1 && y <= second;
            if (!between) rung(s, x, y, ladder[y], Direction.NORTH);
        }
        // Somewhere to stand at its foot.
        s.clear(x - 1, deck + 1, ladder[deck + 1] - 1, x + 1, deck + 2, ladder[deck + 1] - 1);
        // The first yard: a nest, and a plank out to the post.
        int a = ladder[first + 1], out = a - 6;
        nest(s, x, first, a);
        for (int z = out + 2; z < a - 2; z++) plank(s, x, first, z);
        for (int y = first; y <= second + 1; y++) {
            s.set(x, y, out, Blocks.STRIPPED_SPRUCE_LOG);
            if (y > first) rung(s, x, y, out + 1, Direction.SOUTH);
        }
        s.set(x, first, out + 1, Blocks.SPRUCE_PLANKS);
        // The second yard: the plank back.
        int b = ladder[second + 1];
        nest(s, x, second, b);
        for (int z = out + 2; z < b - 2; z++) plank(s, x, second, z);
        // The mast head, and the socket on it.
        int c = ladder[head + 1];
        nest(s, x, head, c);
        BlockPos socket = new BlockPos(x, head + 2, c + 1);
        s.set(x, head, c + 1, Blocks.STRIPPED_SPRUCE_LOG);
        s.set(x, head + 1, c + 1, Blocks.STRIPPED_SPRUCE_LOG);
        s.set(socket.getX(), socket.getY(), socket.getZ(), Blocks.WAXED_CHISELED_COPPER);
        s.clear(x, head + 3, c + 1, x, head + 5, c + 1);
        return socket;
    }

    private static void rung(Sculpt s, int x, int y, int z, Direction faces) {
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, faces);
        BlockPos behind = new BlockPos(x, y, z).relative(faces.getOpposite());
        s.set(behind.getX(), behind.getY(), behind.getZ(), Blocks.STRIPPED_SPRUCE_LOG);
        s.set(x, y, z, ladder);
    }

    /** Boards three wide north of the ladder, with air over them. */
    private static void nest(Sculpt s, int x, int y, int ladder) {
        s.clear(x - 1, y + 1, ladder - 3, x + 1, y + 2, ladder - 1);
        // The ladder below may still be a step to the north here: its rung stays.
        for (int dx = -1; dx <= 1; dx++) for (int z = ladder - 2; z < ladder; z++) if (!s.v.at(x + dx, y, z).is(Blocks.LADDER)) s.set(x + dx, y, z, Blocks.SPRUCE_PLANKS);
        s.set(x - 1, y + 1, ladder - 2, Blocks.LANTERN);
    }

    private static void plank(Sculpt s, int x, int y, int z) {
        s.clear(x, y + 1, z, x, y + 2, z);
        s.set(x, y, z, Blocks.SPRUCE_PLANKS);
    }
}
