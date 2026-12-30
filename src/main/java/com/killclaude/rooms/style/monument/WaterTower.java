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
 * The Frontier's: the station's water tower, on four legs astride the line where it crosses the turntable, with a tank of
 * pale staves, three iron hoops, a rusty tin roof and a spout over the rails. The wools go on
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

        // The tower: four legs clear of the rails, a deck, a tank of pale staves bound by three iron hoops, a tin roof.
        BlockState log = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int x : new int[] {-3, 2}) for (int z : new int[] {-3, 2}) for (int h = 0; h <= 2; h++) p.set(x, h, z, log);
        for (int dx = -3; dx <= 2; dx++) for (int dz = -3; dz <= 2; dz++) p.set(dx, 3, dz, slab(Blocks.DARK_OAK_SLAB, true));
        for (int dx = -4; dx <= 3; dx++) for (int dz = -4; dz <= 3; dz++) {
            double r = r(dx, dz);
            if (r <= 3.2) {
                for (int h = 4; h <= 8; h++) {
                    if (r > 2.2 && h % 2 == 0) p.bed(sockets[(h - 4) / 2], dx, h, dz, Blocks.POLISHED_BLACKSTONE.defaultBlockState(), "terracotta");
                    else p.set(dx, h, dz, Blocks.STRIPPED_OAK_WOOD);
                }
            }
            // The roof comes out past the tank and steps in once.
            if (r <= 3.9) p.set(dx, 9, dz, r <= 2.2 ? Blocks.CUT_COPPER.defaultBlockState() : slab(Blocks.CUT_COPPER_SLAB, false));
        }
        // A rail between the legs on the two sides the line does not go through, and a ladder up the west side.
        for (int dx = -2; dx <= 1; dx++) for (int z : new int[] {-3, 2}) p.set(dx, 1, z, Blocks.SPRUCE_FENCE);
        // The spout: a pipe out to the east, over the line, with its chain.
        for (int dx = 3; dx <= 6; dx++) p.set(dx, 5, -1, Blocks.DARK_OAK_FENCE);
        p.set(6, 4, -1, Blocks.CHAIN);
        p.set(6, 3, -1, Blocks.CHAIN);
        for (int x : new int[] {-2, 1}) for (int z : new int[] {-3, 2}) {
            p.wake(x, 2, z, Blocks.CHAIN.defaultBlockState(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }

        // The hours are knots in the table's planks.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 2 + (i + 0.5) / 12 * Math.PI * 2;
            p.mark((int) Math.floor(Math.cos(a) * 8.5), -1, (int) Math.floor(Math.sin(a) * 8.5), Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        p.lit(Blocks.SHROOMLIGHT.defaultBlockState());
    }
}
