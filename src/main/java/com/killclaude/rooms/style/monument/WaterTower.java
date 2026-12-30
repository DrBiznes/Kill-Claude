package com.killclaude.rooms.style.monument;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.style.Monument.Plan.r;

import com.killclaude.rooms.style.Monument;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The Frontier's: the station's water tower, on four legs astride the line where it crosses the turntable. The wools go on
 * three lots of barrels before it. A wool paints one hoop of the tank, in the clay colours of the mesa behind it, and the
 * second one lights the lamps under the deck. The table's own planks and rails stay as they are.
 */
public final class WaterTower implements Monument.Design {
    private static final int[] SOCKETS = {-6, -1, 4};

    @Override
    public String id() {
        return "water_tower";
    }

    @Override
    public void build(Monument.Plan p) {
        BlockState barrel = Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        int[] sockets = new int[3];
        for (int k = 0; k < 3; k++) {
            for (int i = 0; i < 4; i++) p.set(SOCKETS[k] + i % 2, 0, 3 + i / 2, barrel);
            sockets[k] = p.socket(SOCKETS[k], 1, 3);
        }

        // The tower: legs clear of the rails, a deck, the tank in three hoops and a lid.
        for (int x : new int[] {-3, 2}) for (int z : new int[] {-3, 2}) for (int h = 0; h <= 3; h++) p.set(x, h, z, Blocks.STRIPPED_SPRUCE_LOG);
        for (int dx = -4; dx <= 3; dx++) for (int dz = -4; dz <= 3; dz++) {
            double r = r(dx, dz);
            if (dx >= -3 && dx <= 2 && dz >= -3 && dz <= 2) p.set(dx, 4, dz, slab(Blocks.SPRUCE_SLAB, true));
            if (r <= 3.2) {
                for (int h = 5; h <= 7; h++) {
                    if (r > 2.2) p.bed(sockets[h - 5], dx, h, dz, (h == 6 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState(), "terracotta");
                    else p.set(dx, h, dz, Blocks.SPRUCE_PLANKS);
                }
            }
            if (r <= 3.9) p.set(dx, 8, dz, r <= 1.5 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : slab(Blocks.DARK_OAK_SLAB, false));
            if (r <= 1.5) p.set(dx, 9, dz, slab(Blocks.DARK_OAK_SLAB, false));
        }
        // A rail between the legs on the two sides the line does not go through.
        for (int dx = -2; dx <= 1; dx++) for (int z : new int[] {-3, 2}) p.set(dx, 2, z, Blocks.SPRUCE_FENCE);
        for (int x : new int[] {-2, 1}) for (int z : new int[] {-3, 2}) {
            p.wake(x, 3, z, Blocks.CHAIN.defaultBlockState(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }

        // The hours are knots in the table's planks.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 2 + (i + 0.5) / 12 * Math.PI * 2;
            p.mark((int) Math.floor(Math.cos(a) * 8.5), -1, (int) Math.floor(Math.sin(a) * 8.5), Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        p.lit(Blocks.SHROOMLIGHT.defaultBlockState());
    }
}
