package com.killclaude.rooms.content.branches.wreck;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Builds the ship three times at once, each copy lying on another side. Everything here is in the ship's own numbers ({@link Side}). */
final class Hull {
    /** Half the inside: 23 across and 15 high. */
    static final int WIDE = 11, HIGH = 7;
    /** From the inside of the stern to the inside of the bow. */
    static final int STERN = 16, BOW = 207;

    /** The holds, stern to bow. Between them are bulkheads with one tunnel each. */
    enum Hold {
        CABIN(19, 36), GUNS(43, 74), GALLEY(81, 98), LONG(105, 140), FORE(147, 158), MAIN(165, 204);

        final int from, to;

        Hold(int from, int to) {
            this.from = from;
            this.to = to;
        }

        int middle() {
            return (from + to + 1) / 2;
        }
    }

    /** What makes a tunnel's floor: it is level with the hold's floor while the ship lies on that side, and high in a wall otherwise. */
    private static final int REACH = 1;

    private static final Block[] CORALS = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK, Blocks.SMOOTH_SANDSTONE};

    private final Sculpt s;

    Hull(Sculpt s) {
        this.s = s;
    }

    void set(int u, int v, int z, BlockState state) {
        for (Side side : Side.values()) s.set(side.x(u, v), side.y(u, v), z, side.turned(state));
    }

    void box(int u0, int v0, int z0, int u1, int v1, int z1, BlockState state) {
        for (int u = u0; u <= u1; u++) for (int v = v0; v <= v1; v++) for (int z = z0; z <= z1; z++) set(u, v, z, state);
    }

    void box(int u0, int v0, int z0, int u1, int v1, int z1, Block block) {
        box(u0, v0, z0, u1, v1, z1, block.defaultBlockState());
    }

    /** Planks, ribs and lamps, and the holds cut out of it. */
    void build() {
        for (int z = STERN; z <= BOW; z++) {
            boolean rib = z % 6 == 0;
            for (int u = -WIDE - 2; u <= WIDE + 2; u++) for (int v = -HIGH - 2; v <= HIGH + 2; v++) {
                boolean shell = Math.abs(u) > WIDE || Math.abs(v) > HIGH;
                if (shell) set(u, v, z, skin(u, v, z, rib));
                else if (hold(z) == null) set(u, v, z, bulkhead(u, v));
                else set(u, v, z, Sculpt.AIR);
            }
        }
    }

    /**
     * A round window in both sides, with the sea behind it. When the ship lies on that side you walk over it.
     *
     * @param z its middle, half way between two ribs
     */
    void porthole(int z) {
        for (int way : new int[] {-1, 1}) for (int v = -4; v <= 4; v++) for (int dz = -4; dz <= 4; dz++) {
            double r = Math.hypot(v, dz);
            if (r < 1.5) set(way * (WIDE + 1), v, z + dz, BuildingBlocks.SEA_GLASS.get().defaultBlockState());
            else if (r < 2.4) set(way * (WIDE + 1), v, z + dz, BuildingBlocks.PANEL_BRASS.get().defaultBlockState());
            for (int out = 2; out <= 6; out++) {
                int u = way * (WIDE + out);
                boolean edge = out == 6 || r > 3.4 || out == 2 && r > 1.5;
                if (edge) set(u, v, z + dz, (s.roll(u, v, z + dz, 13) < 0.3 ? Blocks.PRISMARINE : Blocks.DARK_PRISMARINE).defaultBlockState());
                else if (out == 5 && s.roll(u, v, z + dz, 14) < 0.45) set(u, v, z + dz, CORALS[(int) (s.roll(u, v, z + dz, 15) * CORALS.length)].defaultBlockState());
                else if (v == 0 && dz == 0 && out == 4) set(u, v, z, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true).setValue(LightBlock.LEVEL, 11));
                else set(u, v, z + dz, Blocks.WATER.defaultBlockState());
            }
        }
    }

    /** A hatch in the deck, with daylight through its glass. */
    void hatch(int z) {
        for (int u = -3; u <= 3; u++) for (int dz = -2; dz <= 2; dz++) {
            boolean frame = Math.abs(u) == 3 || Math.abs(dz) == 2 || u == 0;
            set(u, HIGH + 1, z + dz, (frame ? BuildingBlocks.PANEL_BRASS.get() : BuildingBlocks.SEA_GLASS.get()).defaultBlockState());
            set(u, HIGH + 2, z + dz, Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        }
    }

    /** Timber knees in all four corners of a hold, where the ribs meet the decks. */
    void knees(int z) {
        for (int u : new int[] {-1, 1}) for (int v : new int[] {-1, 1}) {
            set(u * WIDE, v * HIGH, z, log(Direction.Axis.Y));
            if (v < 0) continue;
            set(u * (WIDE - 1), v * HIGH, z, log(Direction.Axis.X));
            set(u * WIDE, v * (HIGH - 1), z, log(Direction.Axis.Y));
        }
    }

    private static Hold hold(int z) {
        for (Hold hold : Hold.values()) if (z >= hold.from && z <= hold.to) return hold;
        return null;
    }

    /** Red on the port side and green to starboard, so that everybody knows at once what will be the floor. */
    private BlockState skin(int u, int v, int z, boolean rib) {
        boolean side = Math.abs(u) > WIDE;
        int along = side ? v : u;
        if (rib) {
            boolean lamp = side ? Math.abs(v) == 4 : Math.abs(u) == 7;
            return lamp ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : log(side ? Direction.Axis.Y : Direction.Axis.X);
        }
        if (side && Math.abs(along) <= HIGH && Math.abs(along) >= 5) return (u < 0 ? Blocks.RED_TERRACOTTA : Blocks.GREEN_TERRACOTTA).defaultBlockState();
        // The world's band along both sides, half way between the axis and the paint.
        if (side && Math.abs(along) == 4) return BuildingBlocks.CACHE.along(Direction.Axis.Z);
        if (side) return s.roll(u, v, z / 3, 11) < 0.2 ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
        // The deck over you is darker than the boards under you.
        if (v > 0) return Blocks.DARK_OAK_PLANKS.defaultBlockState();
        return s.roll(u / 2, v, z / 4, 12) < 0.25 ? Blocks.STRIPPED_OAK_WOOD.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
    }

    private static BlockState bulkhead(int u, int v) {
        if (Math.abs(v) == HIGH || Math.abs(u) == WIDE || v == 0 || u == 0 || Math.abs(u) == 6) return Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
        // Sun through what is left of the glass.
        return (Math.abs(v) == 4 && Math.abs(u) == 3 ? Blocks.OCHRE_FROGLIGHT : u < -6 ? Blocks.RED_TERRACOTTA : u > 6 ? Blocks.GREEN_TERRACOTTA : Blocks.SPRUCE_PLANKS).defaultBlockState();
    }

    static BlockState log(Direction.Axis axis) {
        return Blocks.DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
    }

    /** The middle of a tunnel that is at floor height while the ship lies on {@code floor}. */
    private static int[] tunnel(Side floor) {
        return switch (floor) {
            case PORT -> new int[] {-WIDE + REACH, 0};
            case KEEL -> new int[] {0, -HIGH + REACH};
            case STARBOARD -> new int[] {WIDE - REACH, 0};
        };
    }

    /** A way through a bulkhead, three by three, with a lit frame. */
    void tunnel(Side floor, int z0, int z1) {
        int[] c = tunnel(floor);
        for (int z : new int[] {z0, z1}) for (int du = -2; du <= 2; du++) for (int dv = -2; dv <= 2; dv++) {
            int u = c[0] + du, v = c[1] + dv;
            if (Math.abs(u) > WIDE || Math.abs(v) > HIGH) continue;
            set(u, v, z, (Math.abs(du) == 2 && Math.abs(dv) == 2 ? Blocks.OCHRE_FROGLIGHT : BuildingBlocks.PANEL_BRASS.get()).defaultBlockState());
        }
        box(c[0] - 1, c[1] - 1, z0, c[0] + 1, c[1] + 1, z1, Sculpt.AIR);
    }

    /** A grate across a tunnel. In all three copies, because it is one door. */
    void door(Site site, String id, Side floor, int z, boolean shut) {
        int[] c = tunnel(floor);
        List<BlockPos> cells = new ArrayList<>();
        for (Side side : Side.values()) for (int du = -1; du <= 1; du++) for (int dv = -1; dv <= 1; dv++) cells.add(new BlockPos(side.x(c[0] + du, c[1] + dv), side.y(c[0] + du, c[1] + dv), z));
        BlockState closed = Blocks.WAXED_COPPER_GRATE.defaultBlockState();
        if (shut) for (BlockPos p : cells) s.set(p.getX(), p.getY(), p.getZ(), closed);
        site.doors.put(id, new Site.Door(id, List.copyOf(cells), closed, shut));
    }
}
