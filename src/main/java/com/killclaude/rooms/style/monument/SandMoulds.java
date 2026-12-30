package com.killclaude.rooms.style.monument;

import static com.killclaude.rooms.sculpt.Sculpt.stairs;
import static com.killclaude.rooms.style.Monument.Plan.r;

import com.killclaude.rooms.style.Monument;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Sandbox's: three red sand pies turned out of a bucket in the castle's hall, a pinwheel on a lolly stick behind them, and
 * white sand raked in rings round it all. A wool on a pie colours the raked sand of its side, as coloured play sand, and the
 * second one gives the pinwheel its four colours.
 */
public final class SandMoulds implements Monument.Design {
    /** Where each socket's pie is, and how many blocks it stands on. */
    private static final int[][] PIES = {{-5, 3, 1}, {-1, 1, 0}, {3, 3, 1}};
    private static final BlockState[] SAILS = {Blocks.RED_CONCRETE.defaultBlockState(), Blocks.YELLOW_CONCRETE.defaultBlockState(), Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(), Blocks.LIME_CONCRETE.defaultBlockState()};

    @Override
    public String id() {
        return "sand_moulds";
    }

    @Override
    public void build(Monument.Plan p) {
        for (int[] pie : PIES) {
            int socket = pie(p, pie[0], pie[1], pie[2]);
            rake(p, socket);
            // The middle pie's flags would stand in the pinwheel, so it has none of its own.
            if (pie[0] != -1) flag(p, socket, pie[0] < 0 ? pie[0] - 1 : pie[0] + 2, pie[1] - 2, pie[0] < 0 ? -1 : 1);
        }
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 2 + (i + 0.5) / 12 * Math.PI * 2;
            p.mark((int) Math.floor(Math.cos(a) * 8.5), -1, (int) Math.floor(Math.sin(a) * 8.5), Blocks.CHISELED_SANDSTONE.defaultBlockState());
        }
        pinwheel(p);
        // The hall has a roof: light nobody sees, so the toys are as bright as toys.
        for (int x : new int[] {-7, -3, 2, 6}) for (int z : new int[] {0, 6}) p.set(x, 7, z, Blocks.LIGHT);
        // Lolly sticks with a lantern, as before the bells.
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? -6 : 5, z = i < 2 ? -6 : 5;
            p.set(x, 0, z, Blocks.CUT_SANDSTONE);
            p.set(x, 1, z, Blocks.BIRCH_FENCE);
            p.set(x, 2, z, Blocks.LANTERN);
        }
    }

    private static boolean pieAt(int dx, int dz) {
        for (int[] pie : PIES) if (dx >= pie[0] - 1 && dx <= pie[0] + 2 && dz >= pie[1] - 1 && dz <= pie[1] + 2) return true;
        return false;
    }

    /** Four by four at the foot with a sloped edge, and the socket on its middle. */
    private static int pie(Monument.Plan p, int x, int z, int up) {
        for (int dx = -1; dx <= 2; dx++) for (int dz = -1; dz <= 2; dz++) {
            boolean west = dx == -1, east = dx == 2, north = dz == -1, south = dz == 2;
            if ((west || east) && (north || south)) p.set(x + dx, 0, z + dz, Blocks.RED_SANDSTONE_SLAB);
            else if (west || east || north || south) p.set(x + dx, 0, z + dz, stairs(Blocks.RED_SANDSTONE_STAIRS, west ? Direction.EAST : east ? Direction.WEST : north ? Direction.SOUTH : Direction.NORTH, false));
        }
        int socket = p.socket(x, up + 1, z);
        for (int i = 0; i < 4; i++) {
            for (int h = 0; h < up; h++) p.set(x + i % 2, h, z + i / 2, Blocks.CUT_RED_SANDSTONE);
            p.band(socket, x + i % 2, up, z + i / 2, Blocks.CHISELED_RED_SANDSTONE.defaultBlockState(), "terracotta");
        }
        return socket;
    }

    /** Two rings of raked sand in the floor. The left pie has the south-west of them, the right one the south-east, the middle one the north. */
    private static void rake(Monument.Plan p, int socket) {
        for (int dx = -8; dx < 8; dx++) for (int dz = -8; dz < 8; dz++) {
            double r = r(dx, dz);
            boolean ring = r >= 4.5 && r < 5.5 || r >= 6.5 && r < 7.5;
            if (!ring || pieAt(dx, dz) || dz > 0 && dx >= -2 && dx <= 1) continue;
            if ((dz < 0 ? 1 : dx < 0 ? 0 : 2) != socket) continue;
            p.bed(socket, dx, -1, dz, Blocks.WHITE_CONCRETE_POWDER.defaultBlockState(), "concrete_powder");
        }
    }

    /** A paper flag stuck in the sand behind a pie: a thin stick with a small pennant, which takes the pie's colour. */
    private static void flag(Monument.Plan p, int socket, int x, int z, int way) {
        for (int h = 0; h <= 4; h++) p.set(x, h, z, Blocks.BIRCH_FENCE);
        for (int[] at : new int[][] {{1, 4}, {2, 4}, {1, 3}}) p.bed(socket, x + way * at[0], at[1], z, Blocks.WHITE_WOOL.defaultBlockState(), "wool");
    }

    /** Flat, facing south: four sails round a pin on a lolly stick, white until the second wool. */
    private static void pinwheel(Monument.Plan p) {
        for (int dx = -1; dx <= 0; dx++) for (int h = 0; h <= 4; h++) p.set(dx, h, -4, Blocks.STRIPPED_BIRCH_LOG);
        for (int dx = -4; dx < 4; dx++) for (int h = 2; h <= 8; h++) {
            double u = dx + 0.5, v = h - 5;
            if (Math.abs(u) < 1 && Math.abs(v) < 1) {
                p.wake(dx, h, -3, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
                continue;
            }
            int sail = u > 0 ? v > 0 ? 0 : 3 : v > 0 ? 1 : 2;
            double a = sail == 0 ? u : sail == 1 ? v : sail == 2 ? -u : -v, b = sail == 0 ? v : sail == 1 ? -u : sail == 2 ? -v : u;
            if (a >= b && a <= 3.6) p.wake(dx, h, -3, (sail % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.WHITE_CONCRETE).defaultBlockState(), SAILS[sail]);
        }
    }
}
