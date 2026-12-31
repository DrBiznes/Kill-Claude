package com.killclaude.rooms.style;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;

/**
 * Where a wing's wool waits: a pedestal under a small roofed gate, with a sign hanging over the wool that says how to take it.
 * The floor round it is a gray flower that gets its colour back with the wool ({@code level/WoolShow}).
 */
public final class WoolStand {
    private WoolStand() {}

    /**
     * Needs a flat 5 by 5, six blocks of air, and three more blocks of open floor in front.
     *
     * @param x,feet,z the open block the pedestal stands in; the wool floats above it
     * @param front    the side players come from
     */
    public static void build(Site site, Sculpt s, String wing, int x, int feet, int z, Direction front) {
        Direction side = front.getClockWise();
        List<BlockPos> petals = new ArrayList<>();
        for (int a = -2; a <= 2; a++) {
            for (int b = -2; b <= 2; b++) {
                if (Math.abs(a) == 2 && Math.abs(b) == 2) continue;
                BlockPos p = new BlockPos(x, feet - 1, z).relative(side, a).relative(front, b);
                // Four petals out along the axes, four short ones between them.
                boolean petal = (a == 0 || b == 0 || Math.abs(a) == Math.abs(b)) && (a != 0 || b != 0);
                if (petal) petals.add(p);
                s.set(p.getX(), p.getY(), p.getZ(), petal ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.CALCITE);
            }
        }
        BlockPos middle = new BlockPos(x, feet - 1, z);
        petals.sort(Comparator.comparingDouble(p -> p.distSqr(middle)));
        s.set(x, feet - 1, z, s.look.light);

        // The pedestal: a wide foot of steps, and the wool over it.
        s.set(x, feet, z, s.look.stand);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(x + d.getStepX(), feet, z + d.getStepZ(), stairs(s.look.step, d.getOpposite(), false));
        BlockPos wool = new BlockPos(x, feet + 1, z);
        s.set(wool.getX(), wool.getY(), wool.getZ(), Sculpt.AIR);
        site.wools.put(wing, wool);
        site.stands.put(wing, new Site.Stand(wool, front, List.copyOf(petals)));

        // The gate: two slim posts on fat feet, a beam, a tiled roof with deep eaves, two lanterns and the sign.
        var beam = s.look.beam.hasProperty(RotatedPillarBlock.AXIS) ? s.look.beam : Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState();
        Block fence = fence(beam.getBlock());
        for (int a = -2; a <= 2; a++) {
            BlockPos p = new BlockPos(x, feet, z).relative(side, a);
            int px = p.getX(), pz = p.getZ();
            s.set(px, feet + 4, pz, beam.setValue(RotatedPillarBlock.AXIS, side.getAxis()));
            s.set(px, feet + 5, pz, slab(Blocks.BRICK_SLAB, false));
            for (Direction out : new Direction[] {front, front.getOpposite()}) {
                s.set(px + out.getStepX(), feet + 4, pz + out.getStepZ(), stairs(Blocks.BRICK_STAIRS, out.getOpposite(), false));
            }
            if (Math.abs(a) == 2) {
                s.set(px, feet, pz, s.look.foot);
                s.set(px, feet + 1, pz, fence);
                s.set(px, feet + 2, pz, fence);
                s.set(px, feet + 3, pz, beam);
                s.set(px - front.getStepX(), feet, pz - front.getStepZ(), Onb.FLOWERS);
                s.set(px + front.getStepX(), feet, pz + front.getStepZ(), slab(s.look.slab, false));
            } else if (a != 0) {
                s.set(px, feet + 3, pz, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
        s.hangingSign(x, feet + 3, z, front, "killclaude.sign.take_wool", 4, "key.attack");
    }

    /** The fence of the same wood as a stripped log. */
    private static Block fence(Block log) {
        String wood = BuiltInRegistries.BLOCK.getKey(log).getPath().replace("stripped_", "").replace("_wood", "").replace("_log", "");
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(wood + "_fence")).orElse(Blocks.BIRCH_FENCE);
    }
}
