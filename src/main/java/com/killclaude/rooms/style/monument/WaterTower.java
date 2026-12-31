package com.killclaude.rooms.style.monument;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;
import static com.killclaude.rooms.style.Monument.Plan.r;

import com.killclaude.rooms.block.TankStaveBlock;
import com.killclaude.rooms.style.Monument;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The Frontier's: the station's water tower, beside the line where it crosses the turntable. Four thin splayed legs with
 * crossed bracing, a round tank of staves with three thin iron hoops, a pointed tin roof, the spout swung out over the
 * line and a ladder. The wools go on three lots of barrels before it: a wool paints one hoop, and the second one lights
 * the lamps under the tank. The table's own planks and rails stay as they are.
 */
public final class WaterTower implements Monument.Design {
    private static final int[] SOCKETS = {-8, -1, 6};
    /** How far north of the monument's middle the tower stands. */
    private static final int MID = -4;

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

        // Legs: one log wide and five high, a step further out at the foot than under the tank, braced crosswise. The tower
        // stands just north of the line, so that all of them show over the barrels.
        BlockState leg = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        for (int z : new int[] {MID - 3, MID + 2}) {
            for (int h = 0; h <= 3; h++) {
                int out = h < 2 ? 1 : 0;
                p.set(-3 - out, h, z, leg);
                p.set(2 + out, h, z, leg);
            }
        }
        // One cross, in front: more would only hide the legs.
        for (int[] at : new int[][] {{-2, 0}, {1, 0}, {-1, 1}, {0, 1}, {-1, 2}, {0, 2}, {-2, 3}, {1, 3}}) p.set(at[0], at[1], MID + 2, Blocks.SPRUCE_FENCE);

        // The deck, and the tank on it: eight across and eight-sided in plan, three rows of staves with a hoop round each.
        p.kind("hoop", TankStaveBlock::painted);
        for (int dx = -5; dx <= 4; dx++) for (int dz = -5; dz <= 4; dz++) {
            if (r(dx, dz) <= 4.6) p.set(dx, 4, MID + dz, slab(Blocks.DARK_OAK_SLAB, true));
            if (!tank(dx, dz)) continue;
            boolean shell = !tank(dx - 1, dz) || !tank(dx + 1, dz) || !tank(dx, dz - 1) || !tank(dx, dz + 1);
            for (int h = 5; h <= 7; h++) {
                if (shell) p.bed(sockets[h - 5], dx, h, MID + dz, TankStaveBlock.of(TankStaveBlock.Band.IRON), "hoop");
                else p.set(dx, h, MID + dz, Blocks.SPRUCE_PLANKS);
            }
        }

        // The roof: eaves past the tank, and a cone of gray tin to a point.
        for (int dx = -5; dx <= 4; dx++) for (int dz = -5; dz <= 4; dz++) {
            double r = r(dx, dz);
            if (r <= 4.6) p.set(dx, 8, MID + dz, r <= 1.6 ? Blocks.DEEPSLATE_TILES.defaultBlockState() : r <= 3.2 ? stairs(Blocks.DEEPSLATE_TILE_STAIRS, inward(dx, dz), false) : slab(Blocks.DEEPSLATE_TILE_SLAB, false));
            if (r <= 1.6) p.set(dx, 9, MID + dz, stairs(Blocks.DEEPSLATE_TILE_STAIRS, inward(dx, dz), false));
        }

        // The spout: an arm from the tank out and over the north rail, and the pipe hanging from its end.
        BlockState arm = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        for (int[] at : new int[][] {{4, -3}, {5, -3}, {5, -2}, {6, -2}, {6, -1}, {7, -1}}) p.set(at[0], 6, at[1], arm);
        for (int h = 3; h <= 5; h++) p.set(7, h, -1, Blocks.DARK_OAK_FENCE);
        p.set(7, 2, -1, Blocks.CHAIN);

        // The ladder, up its own post on the west side.
        for (int h = 0; h <= 6; h++) {
            p.set(-5, h, MID, Blocks.STRIPPED_SPRUCE_LOG);
            p.set(-6, h, MID, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        }

        for (int x : new int[] {-2, 1}) for (int z : new int[] {MID - 2, MID + 1}) {
            p.wake(x, 3, z, Blocks.CHAIN.defaultBlockState(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }

        // The hours are knots in the table's planks.
        for (int i = 0; i < 12; i++) {
            double a = Math.PI / 2 + (i + 0.5) / 12 * Math.PI * 2;
            p.mark((int) Math.floor(Math.cos(a) * 8.5), -1, (int) Math.floor(Math.sin(a) * 8.5), Blocks.DARK_OAK_PLANKS.defaultBlockState());
        }
        p.lit(Blocks.SHROOMLIGHT.defaultBlockState());
    }

    private static boolean tank(int dx, int dz) {
        return r(dx, dz) <= 3.9;
    }

    /** The way a step of the roof rises: towards the middle. */
    private static Direction inward(int dx, int dz) {
        double x = dx + 0.5, z = dz + 0.5;
        if (Math.abs(x) > Math.abs(z)) return x < 0 ? Direction.EAST : Direction.WEST;
        return z < 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
