package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.ranch.Building;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The ranch (docs/SUBAGENTS.md §6 and §6b): an open meadow with a rail fence round it, and the rancher's desk by the way in.
 * The barn stands on its east side ({@link RanchBarn}), the ranch house on a knoll behind it ({@link RanchHouse}), and the
 * windmill, pond, orchard and fields round about ({@link RanchGrounds}, {@link RanchGarden}). What is built on the meadow has its spot in {@link RanchSites}. Who lives here and the toys
 * are {@code ranch/life}. All positions are level coordinates.
 */
public final class HubRanch {
    private HubRanch() {}

    private static final Plot PLOT = Homestead.plot("ranch");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** The fence is an eight-cornered ring: this far to its four straight sides, and {@link #CORNER} for both added to its cut corners. */
    static final int FENCE = 21;
    private static final double CORNER = FENCE * 1.41;

    /** The middle of the meadow, on the ground, and how far the Subagents run from it. */
    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F, CZ + 0.5);
    public static final double RUN = FENCE - 2.2;
    /** Within this of the middle you are at the ranch: the meadow, the barn and the yard before the house. */
    public static final double REACH = 37;

    /** In front of the barn's door. */
    public static final Vec3 DOOR = new Vec3(RanchBarn.X0 - 3.5, F, CZ + 0.5);

    /** The seesaw's middle: its plank lies along x. The barrel rolls along z from here. */
    public static final Vec3 SEESAW = new Vec3(CX - 1.5, F, CZ - 17.5);
    public static final Vec3 BARREL = new Vec3(CX + 1.5, F, CZ + 8.5);
    public static final double SEESAW_HALF = 2.4, BARREL_HALF = 4;
    public static final Vec3 BALL = new Vec3(CX - 4.5, F, CZ - 4.5);

    /** The campfire, with its ring of stones round it. */
    static final BlockPos FIRE = new BlockPos(CX - 3, F, CZ + 6);

    /** Where the training dummy stands, on the ground. Three blocks round it are flat and empty. */
    public static final Vec3 DUMMY = new Vec3(CX + 9.5, F, CZ + 9.5);

    /** The loom in the sewing room, upstairs in the ranch house. It and the other three things there are in {@link RanchSewing}. */
    public static final BlockPos BENCH = new BlockPos(RanchHouse.X0 + 1, RanchHouse.UP + 1, RanchHouse.RIDGE + 3);

    /** The rancher's desk, left of the way in: his book lies open on it, and he stands beside it. A click on the book is a click on him. */
    private static final int DX = CX - 12, DZ = CZ - 5;
    public static final BlockPos BOOK = new BlockPos(DX, F, DZ);

    /** Beds of hay in the barn for whoever is having a nap. */
    public static final List<Vec3> BEDS = beds();

    private static List<Vec3> beds() {
        List<Vec3> out = new ArrayList<>();
        // Three stalls on each side of the aisle, three beds in each; the way down the middle stays free.
        for (int row = 0; row < 3; row++) for (int side : new int[] {-1, 1}) for (int i = 3; i <= 7; i += 2) out.add(Site.mid(RanchBarn.X1 - 2 - row * 4, F, CZ + side * i));
        return List.copyOf(out);
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        fence(s);
        gate(s, before);
        RanchBarn.build(s, before);
        RanchHouse.build(s);
        RanchGrounds.build(s);
        toys(s);
        desk(s);
        campfire(s);
        training(s);
        Lodge.path(s, CX - 25, CZ + 0.5, CX - 17, CZ + 0.5, G, 2.4);
        Lodge.path(s, CX - 17, CZ + 0.5, RanchBarn.X0 - 1, CZ + 0.5, G, 2.2);
        // The way up to the house. It leaves the sparring stage its ground.
        Lodge.path(s, CX + 13.5, CZ + 0.5, CX + 14, CZ - 13, G, 1.4);
        // Trodden where they play.
        Lodge.lawn(s, PLOT, (x, z) -> x < RanchBarn.X0 && Math.abs(z - CZ) < 3 || Math.hypot(x - BALL.x, z - BALL.z) < 3 || Math.abs(x - SEESAW.x) < 4 && Math.abs(z - SEESAW.z) < 1.6 || Math.abs(x - BARREL.x) < 1.6 && Math.abs(z - BARREL.z) < BARREL_HALF + 1);
        // Mown, or nobody would see them in the grass.
        List<AABB> taken = RanchSites.taken(Building::first);
        for (int x = CX - 20; x <= CX + 20; x++) for (int z = CZ - 20; z <= CZ + 20; z++) {
            if (!meadow(x, z, 1) || s.v.isAir(x, F, z) || !s.v.at(x, F, z).canBeReplaced() && !(s.v.at(x, F, z).getBlock() instanceof BushBlock)) continue;
            // None before the desk, where it would catch the click.
            int px = x, pz = z;
            if (s.roll(x, F, z, 1421) > 0.07 || taken.stream().anyMatch(box -> box.inflate(1).contains(px + 0.5, F + 0.5, pz + 0.5))) s.set(x, F, z, Sculpt.AIR);
        }
        s.sign(CX - 18, F, CZ + 4, Direction.WEST, "killclaude.ranch.sign", 4, "key.use", "key.sneak");
        site.labels.put("rancher", Site.mid(DX + 2, F, DZ + 1));
        site.arrival("ranch", CX - 17.5, F, CZ + 0.5, -90);
        cameras(site);
    }

    private static void cameras(Site site) {
        site.camera("ranch_corner", CX - 18, F + 1, CZ + 24, CX - 11, F - 1, CZ + 17).camera("ranch_fence_below", CX - 25, F - 0.5, CZ + 23, CX - 12, F, CZ + 14).camera("ranch_creek", CX + 26, F, CZ + 66, CX + 18, F - 3, CZ + 43).camera("ranch_field", CX + 17, F + 8, CZ + 10, CX + 31, F, CZ + 25).camera("ranch_corner_up", CX - 26, F + 14, CZ + 26, CX - 14, F - 1, CZ + 14)
                .camera("ranch_out", CX - 30, F + 13, CZ + 24, CX + 16, F + 3, CZ - 8).camera("ranch_in", CX - 17, F + 2, CZ + 1, CX + 22, F + 6, CZ - 2)
                .camera("ranch_approach", CX - 34, F + 3, CZ + 2, CX + 10, F + 5, CZ - 2)
                .camera("ranch_aerial", CX - 30, F + 44, CZ + 44, CX + 14, F, CZ - 4).camera("ranch_back", CX + 70, F + 30, CZ + 46, CX + 16, F + 3, CZ - 4)
                .camera("ranch_barn", RanchBarn.X0 + 1.5, F + 3, CZ + 0.5, RanchBarn.X1, F + 3, CZ + 0.5).camera("ranch_loft", RanchBarn.X0 + 9.5, F + 7.6, CZ + 6.5, RanchBarn.X0 + 2, F + 6, CZ - 4)
                .camera("ranch_barn_front", CX - 2, F + 4, CZ + 6, RanchBarn.X0, F + 7, CZ - 1)
                .camera("ranch_house", CX + 8, F + 8, CZ - 6, CX + 26, F + 10, CZ - 34).camera("ranch_house_in", CX + 19.5, F + 7, CZ - 31.3, CX + 32, F + 6, CZ - 37)
                .camera("ranch_kitchen", RanchHouse.X0 + 3.2, RanchHouse.H + 3.2, RanchHouse.Z0 + 8.8, RanchHouse.X0 + 5.6, RanchHouse.H + 2.0, RanchHouse.Z0 + 2)
                .camera("ranch_house_up", CX + 19, F + 12, CZ - 31, CX + 32, F + 11, CZ - 37)
                .camera("ranch_mill", CX + 14, F + 6, CZ + 18, CX + 37, F + 12, CZ + 31).camera("ranch_pond", CX + 22, F + 7, CZ + 24, CX + 8, F - 2, CZ + 42)
                .camera("ranch_steps", CX + 20.5, F + 5.5, CZ - 11.5, CX + 22.5, F + 3, CZ - 21).camera("ranch_steps_side", CX + 11, F + 9, CZ - 16, CX + 24, F + 2, CZ - 21)
                .camera("ranch_stair", RanchHouse.X0 + 12.5, RanchHouse.H + 3.2, RanchHouse.Z0 + 7.5, RanchHouse.X0 + 6, RanchHouse.H + 2.2, RanchHouse.Z0 + 1.5)
                .camera("ranch_dummy", CX + 1, F + 4, CZ + 2, CX + 11, F + 1, CZ + 11)
                .camera("ranch_bench", RanchHouse.X0 + 5.5, RanchHouse.UP + 2.6, RanchHouse.RIDGE + 1.5, RanchHouse.X0 + 1.5, RanchHouse.UP + 1.5, RanchHouse.RIDGE + 3)
                // The sewing room: the west wall, the mirror's corner, and the north end by the stair.
                .camera("ranch_sewing", RanchHouse.X0 + 9.5, RanchHouse.UP + 3.4, RanchHouse.RIDGE + 0.5, RanchHouse.X0 + 1, RanchHouse.UP + 2, RanchHouse.RIDGE + 0.5)
                .camera("ranch_sewing_mirror", RanchHouse.X0 + 2.5, RanchHouse.UP + 3, RanchHouse.RIDGE - 2.5, RanchHouse.X0 + 5, RanchHouse.UP + 1.8, RanchHouse.Z1 - 1)
                .camera("ranch_sewing_pot", RanchHouse.X0 + 5.5, RanchHouse.UP + 3, RanchHouse.RIDGE + 3.5, RanchHouse.X0 + 1.5, RanchHouse.UP + 1.5, RanchHouse.RIDGE - 3.5)
                .camera("ranch_desk", CX - 7, F + 2.4, CZ + 2, CX - 12, F + 1.4, CZ - 5)
                .camera("ranch_fire", CX - 9, F + 3, CZ + 1, CX - 2.5, F, CZ + 6.5).camera("ranch_north", CX - 4, F + 5, CZ + 5, CX - 4, F + 1, CZ - 16)
                .camera("ranch_south", CX, F + 6, CZ - 4, CX, F, CZ + 17).camera("ranch_tunnel", CX - 16, F + 2, CZ - 3, CX - 14.5, F + 2, CZ - 14).camera("ranch_meadow", CX - 0.5, F + 46, CZ + 22, CX, F, CZ + 1);
        // One before each spot, for whoever builds on it.
        List<RanchSites.Spot> spots = new ArrayList<>(List.of(RanchSites.FLOWER_BED));
        for (Building one : new Building[] {Building.TRAMPOLINE, Building.SPARRING_STAGE, Building.SWIMMING_POOL}) spots.add(RanchSites.of(one));
        for (RanchSites.Spot spot : spots) site.camera("ranch_site_" + spot.id(), spot.before(8).add(3, 5, 0), spot.middle().add(0, 1, 0), 70);
    }

    /** Whether this column is inside the fence, at least {@code in} blocks. */
    static boolean meadow(int x, int z, double in) {
        int dx = Math.abs(x - CX), dz = Math.abs(z - CZ);
        return Math.max(dx, dz) <= FENCE - in && dx + dz <= CORNER - in;
    }

    /** A rail fence, eight-cornered, with a post every few blocks and now and then a lantern. The barn closes its east side. */
    private static void fence(Sculpt s) {
        for (int x = CX - FENCE - 1; x <= CX + FENCE + 1; x++) {
            for (int z = CZ - FENCE - 1; z <= CZ + FENCE + 1; z++) {
                // Closed side to side: whatever has a neighbour inside, also over a corner.
                if (meadow(x, z, 0) || x >= RanchBarn.X0 - 1 && Math.abs(z - CZ) <= 10) continue;
                boolean edge = false;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) edge |= meadow(x + dx, z + dz, 0);
                // The ways out: to the road, up to the house and down to the pond.
                int dx = x - CX, dz = z - CZ;
                if (!edge || dx < 0 && Math.abs(dz) <= 3 || dx >= 13 && dz >= -15 && dz <= -12 || dx >= 12 && dz >= 14 && dz <= 17) continue;
                boolean post = Math.floorMod(x + z, 5) == 0 || Math.floorMod(x - z, 9) == 0;
                // Where the land falls away from the meadow's edge, it is banked up under the fence.
                for (int y = G; y > G - 8 && !s.v.isFull(x, y, z); y--) s.set(x, y, z, y == G ? Blocks.GRASS_BLOCK : Blocks.DIRT);
                s.set(x, F, z, post ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_FENCE);
                if (post) s.set(x, F + 1, z, Math.floorMod(x + z, 15) == 0 ? Blocks.LANTERN : Blocks.SPRUCE_SLAB);
            }
        }
    }

    /** Two stone piers with lanterns and a timber arch. The face over it has two eyes and a line, like theirs. */
    private static void gate(Sculpt s, boolean before) {
        int gx = CX - 21;
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * 4, high = before && side > 0 ? 7 : 6;
            s.box(gx - 1, F, z - 1, gx, F + 1, z + 1, Lodge.FOOT);
            s.box(gx - 1, F + 2, z - 1, gx, F + 2, z + 1, Blocks.STONE_BRICK_SLAB);
            s.box(gx - 1, F + 2, z, gx, F + 3, z, Lodge.BRICK);
            s.box(gx, F + 2, z, gx, F + high, z, Lodge.POST);
            s.set(gx - 1, F + 4, z, Blocks.LANTERN);
            s.set(gx, F + high + 1, z, Blocks.LANTERN);
        }
        s.box(gx, F + 6, CZ - 5, gx, F + 6, CZ + 5, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        for (int side : new int[] {-1, 1}) {
            s.set(gx, F + 5, CZ + side * 3, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.NORTH : Direction.SOUTH, true));
            s.set(gx, F + 5, CZ + side * 2, Lodge.HANGING);
        }
        // The board hangs in the middle of the beam, with a little roof of its own.
        s.box(gx, F + 6, CZ - 1, gx, F + 8, CZ + 1, Blocks.STRIPPED_OAK_WOOD);
        s.box(gx, F + 9, CZ - 1, gx, F + 9, CZ + 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        for (int side : new int[] {-1, 1}) {
            s.set(gx, F + 8, CZ + side * 2, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, side < 0 ? Direction.SOUTH : Direction.NORTH, false));
            s.set(gx - 1, F + 8, CZ + side, facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.WEST));
        }
        s.set(gx - 1, F + 7, CZ, facing(Blocks.DARK_OAK_TRAPDOOR, Direction.WEST).setValue(BlockStateProperties.OPEN, true));
    }

    /** A ring of trodden sand for the dummy, and a flag at each corner. */
    private static void training(Sculpt s) {
        int dx0 = (int) Math.floor(DUMMY.x), dz0 = (int) Math.floor(DUMMY.z);
        for (int x = dx0 - 5; x <= dx0 + 5; x++) for (int z = dz0 - 5; z <= dz0 + 5; z++) {
            double d = Math.hypot(x - dx0, z - dz0);
            if (d > 4.3) continue;
            s.set(x, G, z, d > 3.3 ? Blocks.RED_TERRACOTTA : d > 1.3 ? Blocks.SMOOTH_SANDSTONE : d > 0.5 ? Blocks.CHISELED_SANDSTONE : Blocks.HAY_BLOCK);
            s.set(x, F, z, Sculpt.AIR);
        }
        for (int ox : new int[] {-3, 3}) for (int oz : new int[] {-3, 3}) {
            s.box(dx0 + ox, F, dz0 + oz, dx0 + ox, F + 1, dz0 + oz, Blocks.SPRUCE_FENCE);
            s.set(dx0 + ox, F + 2, dz0 + oz, ox * oz > 0 ? Blocks.RED_CARPET : Blocks.WHITE_CARPET);
        }
    }

    /** A counter under a little roof, with the book on it and room beside it for whoever keeps it. */
    private static void desk(Sculpt s) {
        s.set(DX - 1, F, DZ, Blocks.BARREL);
        s.set(DX - 1, F + 1, DZ, Blocks.LANTERN);
        s.set(DX, F, DZ, facing(Blocks.LECTERN, Direction.SOUTH).setValue(BlockStateProperties.HAS_BOOK, true));
        s.set(DX + 1, F, DZ, Blocks.STRIPPED_SPRUCE_WOOD);
        s.set(DX + 1, F + 1, DZ, Blocks.FLOWER_POT);
        for (int x : new int[] {DX - 2, DX + 2}) s.box(x, F, DZ, x, F + 2, DZ, Blocks.SPRUCE_FENCE);
        gable(s, DX - 3, DX + 3, DZ, F + 3);
        s.set(DX + 2, F, DZ - 1, Blocks.HAY_BLOCK);
    }

    /** It burns for everybody. The stones lie round it, so nobody walks in by accident. */
    private static void campfire(Sculpt s) {
        int x = FIRE.getX(), z = FIRE.getZ();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (Math.hypot(dx, dz) > 2.3) continue;
            s.set(x + dx, G, z + dz, Math.abs(dx) + Math.abs(dz) < 2 ? Blocks.COARSE_DIRT : s.roll(x + dx, G, z + dz, 87) < 0.5 ? Blocks.COARSE_DIRT : Blocks.PACKED_MUD);
            s.set(x + dx, F, z + dz, Sculpt.AIR);
            if (Math.max(Math.abs(dx), Math.abs(dz)) == 1) s.set(x + dx, F, z + dz, slab((dx + dz & 1) == 0 ? Blocks.ANDESITE_SLAB : Blocks.COBBLESTONE_SLAB, false));
        }
        s.set(x, F, z, Blocks.CAMPFIRE);
    }

    /** The little roof over the desk: a ridge along x and a course of tiles to each side. */
    private static void gable(Sculpt s, int x0, int x1, int z, int y) {
        for (int x = x0; x <= x1; x++) {
            s.set(x, y, z - 1, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.SOUTH, false));
            s.set(x, y, z, Blocks.SPRUCE_PLANKS);
            s.set(x, y + 1, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, y, z + 1, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.NORTH, false));
        }
    }

    private static void toys(Sculpt s) {
        // What the plank turns on.
        s.set((int) Math.floor(SEESAW.x), F, (int) Math.floor(SEESAW.z), slab(Blocks.SPRUCE_SLAB, false));
        // Something to roll against at both ends.
        for (int side : new int[] {-1, 1}) s.set((int) Math.floor(BARREL.x), F, (int) Math.floor(BARREL.z + side * (BARREL_HALF + 1.5)), Blocks.HAY_BLOCK);
    }

    /** Whether this is on the ranch's ground, in level coordinates. The house with its porch and the garden belong to it and lie a little further out. */
    public static boolean on(double x, double z) {
        return Math.hypot(x - MIDDLE.x, z - MIDDLE.z) < REACH || x > RanchHouse.X0 - 4 && x < RanchHouse.X1 + 2 && z > RanchHouse.Z0 - 1 && z < RanchHouse.Z1 + 6 || RanchGarden.on(x, z);
    }
}
