package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;

import com.killclaude.rooms.content.hub.HubLayout.Dummy;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The practice range (docs/HUB.md §2c): an armory with its Claude behind the counter, a field of trodden earth with dummies
 * near, far, moving and in a crowd, and over it all the first dummy Claude ever made, which came out a little big.
 *
 * <p>What he hands out, which dummies stand and what he writes on his board is {@code world/hub/TrainingGround}'s.
 */
public final class HubRange {
    private static final Plot PLOT = Homestead.plot("range");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** The armory: its open sides look at the road and at the field. */
    private static final int SX0 = CX - 14, SX1 = CX - 10, SZ0 = CZ - 9, SZ1 = CZ + 9;

    /** Whoever is further out than this from the middle has left. */
    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F, CZ + 0.5);
    public static final double REACH = PLOT.radius() + 3;

    /** Where its Claude stands, behind the counter with his back to the racks. */
    public static final Vec3 KEEPER = new Vec3(SX0 + 1.5, F, CZ + 5.5);

    /** The wall blocks behind him that weapons hang on, facing east. Only to look at: what you take, you take from him. */
    public static final List<BlockPos> RACKS = racks();

    /** His board: two signs at the rail, for the last count and the best. */
    public static final BlockPos BOARD_LAST = new BlockPos(SX1 - 1, F + 1, CZ - 7), BOARD_BEST = new BlockPos(SX1 - 1, F + 1, CZ - 6);

    private static List<BlockPos> racks() {
        List<BlockPos> out = new ArrayList<>();
        // Guns are two blocks long.
        for (int row : new int[] {2, 1}) for (int i = 3; i <= 7; i += 2) out.add(new BlockPos(SX0, F + row, CZ + i));
        return List.copyOf(out);
    }

    /** The dummies his screen puts up and takes away together. */
    public enum Group {
        NEAR, FAR, MOVING, CROWD;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Which group a dummy of {@link #DUMMIES} is in, or null if it is none of them. */
    public static Group group(Dummy post) {
        int i = DUMMIES.indexOf(post);
        return i < 0 ? null : i < 3 ? Group.NEAR : i < 5 ? Group.FAR : i < 7 ? Group.MOVING : Group.CROWD;
    }

    /** In code, so that the robot and the tests can find each kind. All look at the shed. */
    static final List<Dummy> DUMMIES = List.of(
            // Close by.
            still(CX - 4, CZ + 3), still(CX - 4, CZ + 7), still(CX - 1, CZ + 5),
            // Far off.
            still(CX + 10, CZ - 7), still(CX + 12, CZ + 6),
            // On rails, across and coming at you.
            new Dummy(new Vec3(CX + 4.5, F, CZ - 11.5), new Vec3(CX + 4.5, F, CZ - 2.5), 4, 90),
            new Dummy(new Vec3(CX - 4.5, F, CZ - 7.5), new Vec3(CX + 1.5, F, CZ - 7.5), 3, 90),
            // Too many at once.
            still(CX + 4, CZ + 10), still(CX + 6, CZ + 9), still(CX + 5, CZ + 12), still(CX + 7, CZ + 11), still(CX + 9, CZ + 10));

    private static Dummy still(int x, int z) {
        return Dummy.still(x + 0.5, F, z + 0.5, 90);
    }

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubRange(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubRange(site, before).make();
    }

    private void make() {
        field();
        shed();
        giant(CX + 13, CZ);
        Lodge.path(s, CX - 18, CZ + 0.5, SX0, CZ + 0.5, G, 2.4);
        Lodge.lawn(s, PLOT, (x, z) -> x >= SX1 && Math.hypot(x - CX, z - CZ) <= 16.2);
        site.camera("range_out", CX - 26, F + 11, CZ + 18, CX + 4, F + 2, CZ - 1).camera("range_racks", CX - 10.5, F + 1.8, CZ + 0.5, SX0, F + 1.2, CZ + 6).camera("range_stores", CX - 10.5, F + 1.8, CZ + 0.5, SX0, F + 0.8, CZ - 6)
                .camera("range_front", CX - 22, F + 3, CZ + 3, SX0, F + 2, CZ).camera("range_field", SX1 - 1, F + 2.2, CZ, CX + 10, F + 3, CZ)
                .camera("range_back", CX + 10, F + 12, CZ - 24, CX - 4, F, CZ + 2);
    }

    private void field() {
        Mix earth = Mix.patches(Blocks.COARSE_DIRT, 4, Blocks.PACKED_MUD, 2, Blocks.ROOTED_DIRT, 1, Blocks.COARSE_DIRT, 2);
        for (int x = SX1; x <= CX + 17; x++) {
            for (int z = CZ - 17; z <= CZ + 17; z++) {
                double d = Math.hypot(x - CX, z - CZ);
                if (d > 16.2) continue;
                s.set(x, G, z, earth);
                // A palisade round the far side, higher and lower as the trunks came.
                if (d > 15.2 && x > CX - 7) {
                    int high = 2 + (int) (s.roll(x, 0, z, 1401) * 2.4) + (x > CX + 6 ? 1 : 0);
                    s.box(x, F, z, x, F + high, z, Blocks.SPRUCE_LOG);
                    if (Math.floorMod(x * 3 + z * 5, 17) == 0) s.set(x, F + high + 1, z, Blocks.LANTERN);
                }
            }
        }
        // Distance marks in the ground: every eight blocks from the shed.
        for (int k = 8; k <= 24; k += 8) for (int z = CZ - 12; z <= CZ + 12; z++) if (Math.hypot(SX1 + k - CX, z - CZ) < 15 && Math.floorMod(z, 3) != 0) s.set(SX1 + k, G, z, k == 8 ? Blocks.STONE_BRICKS : k == 16 ? Blocks.WAXED_CUT_COPPER : Blocks.RED_TERRACOTTA);
        for (Dummy d : DUMMIES) {
            BlockPos a = BlockPos.containing(d.at()), b = BlockPos.containing(d.to());
            for (BlockPos p : BlockPos.betweenClosed(a, b)) s.set(p.getX(), G, p.getZ(), a.equals(b) ? Blocks.HAY_BLOCK : Blocks.STRIPPED_SPRUCE_WOOD);
        }
        // Straw behind the far ones, for whatever misses.
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * 7;
            for (int dz = -1; dz <= 1; dz++) for (int y = 0; y < 3 - Math.abs(dz); y++) if (s.v.isAir(CX + 13, F + y, z + dz)) s.set(CX + 13, F + y, z + dz, y == 1 && dz == 0 ? Blocks.TARGET : Blocks.HAY_BLOCK);
        }
    }

    private void shed() {
        Lodge.Wing roof = new Lodge.Wing(SX0, SZ0, SX1, SZ1, F + 4, false, true, 0);
        Lodge.house(s, G, List.of(roof), Lodge.FILL, Lodge.BOARDS, Lodge.SPRUCE);
        for (int z = SZ0; z <= SZ1; z++) {
            boolean way = Math.abs(z - CZ) < 2;
            if (!way) {
                s.box(SX0, F, z, SX0, F + 2, z, Blocks.STRIPPED_SPRUCE_WOOD);
                s.set(SX0, F + 3, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
                s.set(SX0 - 1, G, z, Lodge.FOOT);
                s.set(SX0 - 1, F, z, Math.floorMod(z - CZ, 3) == 0 ? Lodge.FOOT : Mix.of(facing(Blocks.SPRUCE_TRAPDOOR, Direction.WEST).setValue(BlockStateProperties.OPEN, true)));
            }
            if (Math.abs(z - CZ) == 2 || Math.abs(z - CZ) == 9) s.box(SX0, F, z, SX0, F + 3, z, Lodge.POST);
            if (Math.abs(z - CZ) == 2 || Math.abs(z - CZ) == 9 || Math.abs(z - CZ) == 5) s.box(SX1, F, z, SX1, F + 3, z, Lodge.POST);
            // A rail to lean on while you aim, with gaps to walk out.
            else if (z < CZ - 2 || z > CZ + 5) s.set(SX1, F, z, Blocks.SPRUCE_FENCE);
        }
        for (int d : new int[] {-6, 0, 6}) Lodge.hang(s, SX0 + 2, F + 5, CZ + d, 1);
        counter();
        stores();
        // His board stands in the rail, where whoever shoots from the armory has it beside them.
        s.box(SX1, F, CZ - 7, SX1, F + 2, CZ - 6, Blocks.SPRUCE_PLANKS);
        s.wallSign(BOARD_LAST.getX(), BOARD_LAST.getY(), BOARD_LAST.getZ(), Direction.WEST, "killclaude.hub.sign.range_last", 2);
        s.wallSign(BOARD_BEST.getX(), BOARD_BEST.getY(), BOARD_BEST.getZ(), Direction.WEST, "killclaude.hub.sign.range_best", 2);
    }

    /** South of the way in: he stands between the racks and a counter, and you ask across it. */
    private void counter() {
        int x = SX0 + 2;
        for (int z = CZ + 3; z <= CZ + 8; z++) s.set(x, F, z, z == CZ + 3 || z == CZ + 8 ? Mix.of(facing(Blocks.BARREL, Direction.UP)) : Mix.of(slab(Blocks.SPRUCE_SLAB, true)));
        s.set(SX0 + 1, F, CZ + 2, facing(Blocks.SPRUCE_FENCE_GATE, Direction.NORTH));
        s.set(x, F, CZ + 2, Lodge.POST);
        s.set(x, F + 1, CZ + 2, Blocks.LANTERN);
        s.set(x, F + 1, CZ + 8, before ? Blocks.FLOWER_POT : Blocks.POTTED_DANDELION);
        Lodge.clutter(s, SX0 + 1, F, SZ1 - 1, Direction.NORTH);
    }

    /** North of it: what an armory keeps. Crates of bullets, a stone to sharpen on, and a chest nobody may open but him. */
    private void stores() {
        int x = SX0 + 1;
        for (int z = SZ0 + 1; z <= CZ - 3; z++) {
            int high = z == SZ0 + 1 || z == CZ - 5 ? 2 : z == CZ - 3 ? 0 : 1;
            for (int y = 0; y < high; y++) s.set(x, F + y, z, facing(Blocks.BARREL, y == high - 1 && Math.floorMod(z, 2) == 0 ? Direction.UP : Direction.EAST));
        }
        s.set(x, F, CZ - 3, facing(Blocks.CHEST, Direction.EAST));
        s.set(x + 1, F, SZ0 + 1, Blocks.SMITHING_TABLE);
        s.set(SX0 + 3, F, SZ0 + 1, Blocks.GRINDSTONE.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        s.set(x, F + 1, CZ - 4, Blocks.TARGET);
        s.hangingSign(SX0 - 1, F + 3, CZ, Direction.WEST, "killclaude.hub.sign.armory", 1);
    }

    /** Twice as tall as a house, straw to the fingertips, with a scarf because it gets cold out here. */
    private void giant(int x, int z) {
        Mix straw = Mix.uniform(Blocks.HAY_BLOCK, 7, Blocks.YELLOW_WOOL, 1);
        s.fill(Sdf.cone(x + 0.5, z + 0.5, 2.6, 1.2, G, F + 1), Lodge.FOOT);
        s.box(x, F, z, x, F + 5, z, Blocks.STRIPPED_SPRUCE_WOOD);
        s.fill(Sdf.ellipsoid(x + 0.5, F + 8.5, z + 0.5, 2.5, 4.2, 3.4), straw);
        s.box(x, F + 11, z - 7, x, F + 11, z + 7, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        for (int side : new int[] {-1, 1}) {
            s.fillAir(Sdf.capsule(new Vec3(x + 0.5, F + 11.5, z + 0.5 + side * 2), new Vec3(x + 0.5, F + 11.3, z + 0.5 + side * 5.5), 1.35), straw);
            for (int k = -1; k <= 1; k++) s.set(x + k, F + 11 - Math.abs(k), z + side * 8, Blocks.HAY_BLOCK);
        }
        for (int dz = -2; dz <= 2; dz++) for (int dx = -2; dx <= 2; dx++) if (Math.hypot(dx, dz) < 2.6) s.set(x + dx, F + 13, z + dz, Blocks.ORANGE_WOOL);
        s.box(x - 3, F + 9, z + 2, x - 3, F + 13, z + 2, Blocks.ORANGE_WOOL);
        s.fill(Sdf.rounded(x - 2, F + 14, z - 2, x + 2, F + 18, z + 2, 1.2), Mix.of(Blocks.HAY_BLOCK));
        // Two eyes and a smile, all lit. In the wrong version he looks a little surprised.
        for (int side : new int[] {-1, 1}) s.set(x - 2, F + (before && side > 0 ? 17 : 16), z + side, Blocks.JACK_O_LANTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        s.set(x - 2, F + 15, z, Blocks.BROWN_WOOL);
        for (int side : new int[] {-1, 1}) s.set(x - 2, F + 15, z + side, slab(Blocks.SPRUCE_SLAB, true));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 4.2, F + 19, F + 19), Mix.of(Blocks.BROWN_WOOL));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 2.4, F + 20, F + 21), Mix.of(Blocks.BROWN_WOOL));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 2.6, F + 20, F + 20), Mix.of(Blocks.ORANGE_WOOL));
        Block[] rings = {Blocks.TARGET, Blocks.RED_WOOL, Blocks.WHITE_WOOL};
        for (int dz = -2; dz <= 2; dz++) for (int dy = -2; dy <= 2; dy++) {
            double d = Math.hypot(dz, dy);
            if (d < 2.6) s.set(x - 2, F + 8 + dy, z + dz, rings[(int) Math.round(d)]);
        }
    }
}
