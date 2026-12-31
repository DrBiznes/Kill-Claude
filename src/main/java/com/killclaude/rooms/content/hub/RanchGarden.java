package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.ranch.food.Ingredient;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Garden;
import com.killclaude.rooms.style.Wilds;
import java.util.List;
import java.util.function.BiPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What can be harvested at the ranch: the field, the orchard, the pond and the flower bed. The blocks here are the beds as nobody's garden has
 * them, with everything still small. What is ripe is each player's own, so their own game draws it at the {@link #patches}. All positions are
 * level coordinates.
 */
public final class RanchGarden {
    private RanchGarden() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;
    /** Whoever is this near a bed is at the ranch. */
    private static final double NEAR = 6;

    /** Where a click picks it: any block in here. For the fish it is the end of the dock, from where one casts. */
    public static AABB bed(Ingredient what) {
        return switch (what) {
            case WHEAT -> new AABB(CX + 21, G, CZ + 15, CX + 31, F + 1, CZ + 20);
            case CARROT -> new AABB(CX + 21, G, CZ + 21, CX + 31, F + 1, CZ + 26);
            case APPLE -> new AABB(CX - 17, G, CZ + 26, CX + 2, F + 9, CZ + 43);
            case FISH -> new AABB(CX + 9, G, CZ + 32, CX + 12, F + 1, CZ + 36);
            case DYE_FLOWER -> AABB.of(RanchSites.FLOWER_BED.box());
        };
    }

    /** Over which the hologram floats. */
    public static Vec3 panel(Ingredient what) {
        return bed(what).getCenter().add(0, 1.5, 0);
    }

    /** The water one casts into from the dock. */
    public static AABB water() {
        return new AABB(CX + 2, G - 4, CZ + 27, CX + 23, G + 1, CZ + 47);
    }

    /** Where the ripe ones stand: a patch for each that is ripe, up to all of them. */
    public static List<List<BlockPos>> patches(Ingredient what) {
        return List.of(List.of(BlockPos.containing(bed(what).getCenter())));
    }

    /** Whether somebody there is in the garden, seen from above. */
    static boolean on(double x, double z) {
        for (Ingredient one : Ingredient.values()) {
            AABB bed = bed(one);
            if (x > bed.minX - NEAR && x < bed.maxX + NEAR && z > bed.minZ - NEAR && z < bed.maxZ + NEAR) return true;
        }
        return false;
    }

    static void build(Sculpt s) {
        field(s);
        orchard(s);
        pond(s);
    }

    // ---- The field -------------------------------------------------------------------------------

    private static void field(Sculpt s) {
        int x0 = CX + 21, x1 = CX + 30, z0 = CZ + 15, z1 = CZ + 25;
        // No square: the corners are round, and it bends away from the foot of the windmill's rise.
        double mx = (x0 + x1) / 2.0, mz = (z0 + z1) / 2.0;
        BiPredicate<Integer, Integer> sown = (x, z) -> x >= x0 && x <= x1 && z >= z0 && z <= z1
                && Math.pow(Math.abs(x - mx) / 5.2, 3) + Math.pow(Math.abs(z - mz) / 6.0, 3) <= 1.1
                && Math.hypot(x - (CX + 37), z - (CZ + 31)) > 13 + Math.sin(x * 0.9 + z * 0.6);
        Wilds.field(s, x0, z0, x1, z1, G, sown);
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            if (sown.test(x, z) || RanchGrounds.slope(x, z) != G || x == x0 - 1 && z == z0 + 2) continue;
            boolean beside = false;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) beside |= sown.test(x + dx, z + dz);
            if (!beside) continue;
            if (s.v.isFull(x, G, z) || s.v.isAir(x, F, z)) s.set(x, F, z, Blocks.SPRUCE_FENCE);
        }
        // Somebody to keep the birds off.
        int x = CX + 26, z = CZ + 20;
        s.set(x, G, z, Blocks.COARSE_DIRT);
        s.box(x, F, z, x, F + 1, z, Blocks.SPRUCE_FENCE);
        s.set(x, F + 2, z, Blocks.HAY_BLOCK);
        for (int side : new int[] {-1, 1}) s.set(x, F + 2, z + side, Blocks.SPRUCE_FENCE);
        s.set(x, F + 3, z, facing(Blocks.CARVED_PUMPKIN, Direction.WEST));
        s.set(x, F + 4, z, slab(Blocks.SPRUCE_SLAB, false));
    }

    // ---- The orchard -----------------------------------------------------------------------------

    private static void orchard(Sculpt s) {
        BlockState bloom = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState cherry = Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -15; x <= -1; x += 7) for (int z = 28; z <= 40; z += 6) {
            // That corner is where you step on to the red bridge.
            if (x == -15 && z == 40) continue;
            int px = CX + x, pz = CZ + z, y = RanchGrounds.ground(s, px, pz);
            if (y == Integer.MIN_VALUE) continue;
            s.box(px, y + 1, pz, px, y + 3, pz, Blocks.OAK_LOG);
            Garden.cushion(s, px + 0.5, y + 4.4, pz + 0.5, 2.6, 1.9, (x + z) % 2 == 0 ? cherry : bloom, (x + z) % 2 == 0 ? cherry : bloom, 0, 0.1);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (s.v.isAir(px + d.getStepX(), y + 1, pz + d.getStepZ()) && s.roll(px, y, pz, 1450 + d.ordinal()) < 0.5) s.set(px + d.getStepX(), y + 1, pz + d.getStepZ(), Blocks.PINK_PETALS);
            }
        }
        // A cart of what was picked.
        int y = RanchGrounds.ground(s, CX - 4, CZ + 25);
        if (y == Integer.MIN_VALUE) return;
        s.set(CX - 4, y + 1, CZ + 25, Blocks.COMPOSTER);
        s.set(CX - 3, y + 1, CZ + 25, Blocks.HAY_BLOCK);
        s.set(CX - 3, y + 2, CZ + 25, Blocks.LANTERN);
    }

    // ---- The pond --------------------------------------------------------------------------------

    private static void pond(Sculpt s) {
        // A dock out over the water from the meadow's side.
        for (int z = CZ + 27; z <= CZ + 35; z++) for (int x = CX + 9; x <= CX + 11; x++) {
            s.set(x, G, z, Blocks.SPRUCE_PLANKS);
            s.clear(x, F, z, x, F + 2, z);
            if ((z - CZ) % 4 == 3 && x != CX + 10) {
                s.box(x, G - 3, z, x, G - 1, z, Blocks.SPRUCE_LOG);
                s.set(x, F, z, Blocks.SPRUCE_FENCE);
                s.set(x, F + 1, z, Blocks.LANTERN);
            }
        }
        s.set(CX + 11, F, CZ + 34, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
        s.set(CX + 9, F, CZ + 33, Blocks.BARREL);
        // Lily pads and reeds.
        for (int x = CX + 2; x <= CX + 22; x++) for (int z = CZ + 27; z <= CZ + 46; z++) {
            double r = s.roll(x, G, z, 1460);
            if (s.v.at(x, G - 1, z).is(Blocks.WATER) && s.v.isAir(x, G, z) && r < 0.09) s.set(x, G, z, Blocks.LILY_PAD);
            int y = RanchGrounds.ground(s, x, z);
            if (y != G || !s.v.isAir(x, F, z) || r > 0.5) continue;
            boolean shore = false;
            for (Direction d : Direction.Plane.HORIZONTAL) shore |= s.v.at(x + d.getStepX(), G - 1, z + d.getStepZ()).is(Blocks.WATER);
            if (!shore) continue;
            if (r < 0.2) Garden.tall(s, x, F, z, Blocks.TALL_GRASS);
            else if (r < 0.32) Garden.tall(s, x, F, z, Blocks.LARGE_FERN);
            else s.set(x, F, z, r < 0.42 ? Blocks.BLUE_ORCHID : Blocks.SHORT_GRASS);
        }
        willow(s, CX + 2, CZ + 38);
        // A rock in the creek, to step out on.
        s.set(CX + 15, G - 2, CZ + 41, Blocks.MOSSY_COBBLESTONE);
    }

    /** A willow: a crown with curtains of leaves hanging from it. */
    private static void willow(Sculpt s, int x, int z) {
        int y = RanchGrounds.ground(s, x, z);
        if (y == Integer.MIN_VALUE) return;
        BlockState leaf = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        Garden.limb(s, Blocks.OAK_LOG, new Vec3(x + 0.5, y, z + 0.5), new Vec3(x + 2, y + 6, z - 0.5), 0);
        Garden.cushion(s, x + 2, y + 7, z - 0.5, 4.2, 2.2, leaf, leaf, 0, 0.1);
        for (int dx = -4; dx <= 5; dx++) for (int dz = -5; dz <= 4; dz++) {
            double d = Math.hypot(x + dx + 0.5 - (x + 2), z + dz + 0.5 - (z - 0.5));
            if (d < 2.6 || d > 4.4 || s.roll(x + dx, y, z + dz, 1470) > 0.45) continue;
            int long_ = 2 + (int) (s.roll(x + dx, y, z + dz, 1471) * 4);
            for (int k = 0; k < long_; k++) if (s.v.isAir(x + dx, y + 6 - k, z + dz)) s.set(x + dx, y + 6 - k, z + dz, leaf);
        }
    }
}
