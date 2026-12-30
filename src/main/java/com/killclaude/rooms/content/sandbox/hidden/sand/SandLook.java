package com.killclaude.rooms.content.sandbox.hidden.sand;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Space;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Pale walls on a terracotta foot, acacia posts, and bins of colored sand behind glass. The floor stays quiet: belts and circles have to read on it. */
final class SandLook extends Look {
    private static final BlockState[] BEDS = {Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState(), Blocks.ORANGE_TERRACOTTA.defaultBlockState(), Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.YELLOW_TERRACOTTA.defaultBlockState()};

    SandLook() {
        body = Mix.of(Blocks.SMOOTH_SANDSTONE);
        base = Mix.of(Blocks.TERRACOTTA);
        course = Mix.of(Blocks.CUT_RED_SANDSTONE);
        frieze = (x, y, z, seed, depth) -> BuildingBlocks.SANDBOX.corner().get().defaultBlockState();
        pier = under = Mix.of(Blocks.ORANGE_TERRACOTTA);
        fill = Mix.of(Blocks.ACACIA_PLANKS);
        floor = (x, y, z, seed, depth) -> {
            int u = Math.floorMod(x, 7), w = Math.floorMod(z, 7);
            return (u == 0 && w == 0 ? Blocks.CUT_RED_SANDSTONE : u == 0 || w == 0 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
        };
        border = Mix.of(Blocks.TERRACOTTA);
        rim = Mix.of(Blocks.SMOOTH_RED_SANDSTONE);
        ceiling = Mix.of(Blocks.SMOOTH_SANDSTONE);
        roof = Mix.of(Blocks.TERRACOTTA);
        rock = Mix.of(Blocks.ORANGE_TERRACOTTA);
        dark = Mix.of(Blocks.BROWN_TERRACOTTA);
        cover = Mix.of(Blocks.CUT_SANDSTONE);
        light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        shaft = jamb = Blocks.STRIPPED_ACACIA_WOOD.defaultBlockState();
        beam = Blocks.STRIPPED_ACACIA_WOOD.defaultBlockState();
        foot = head = Blocks.CUT_RED_SANDSTONE.defaultBlockState();
        frame = Blocks.ACACIA_PLANKS.defaultBlockState();
        stand = Blocks.CHISELED_RED_SANDSTONE.defaultBlockState();
        stair = step = Blocks.ACACIA_STAIRS;
        slab = Blocks.ACACIA_SLAB;
    }

    @Override
    public BlockState post(int bay, int v, int down) {
        return v % storey == 5 && down > 2 ? light : shaft;
    }

    /** A bin in every bay: sand in beds behind glass, filled to another height each time, with a lamp over it. */
    @Override
    protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
        double t = Math.abs(c.t());
        if (h < 3 || h > 7 || t > 2.6) return null;
        boolean frame = h == 3 || h == 7 || t > 1.6;
        if (c.layer() == 0) return frame ? Blocks.STRIPPED_ACACIA_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                t > 1.6 ? Direction.Axis.Y : c.in().getClockWise().getAxis()) : Blocks.GLASS.defaultBlockState();
        if (frame) return null;
        int full = 4 + (int) (rollBay(c, floor, 6) * 3);
        if (c.layer() == 1) return h <= full ? BEDS[Math.floorMod(h + c.bay(), BEDS.length)] : Sculpt.AIR;
        return h == full + 1 ? light : body.at(c.x(), c.y(), c.z(), c.seed(), c.depth());
    }
}
