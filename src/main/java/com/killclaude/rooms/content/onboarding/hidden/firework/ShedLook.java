package com.killclaude.rooms.content.onboarding.hidden.firework;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Space;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Cream walls, green bamboo posts, and paper windows with light behind them. The floor stays quiet: kegs and circles have to read on it. */
final class ShedLook extends Look {
    ShedLook() {
        BlockState bamboo = Blocks.BAMBOO_BLOCK.defaultBlockState(), pale = Blocks.STRIPPED_BAMBOO_BLOCK.defaultBlockState();
        body = Mix.of(Blocks.SMOOTH_SANDSTONE);
        base = Mix.of(Blocks.LIME_TERRACOTTA);
        course = Mix.of(Blocks.BAMBOO_PLANKS);
        frieze = Mix.of(Blocks.BAMBOO_PLANKS);
        pier = Mix.of(Blocks.LIME_TERRACOTTA);
        under = Mix.of(Blocks.BAMBOO_PLANKS);
        fill = Mix.of(Blocks.BAMBOO_PLANKS);
        floor = (x, y, z, seed, depth) -> {
            int u = Math.floorMod(x, 6), w = Math.floorMod(z, 6);
            return (u == 0 && w == 0 ? Blocks.CHISELED_SANDSTONE : u == 0 || w == 0 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
        };
        border = Mix.of(Blocks.BAMBOO_PLANKS);
        rim = Mix.of(Blocks.LIME_CONCRETE);
        ceiling = Mix.of(Blocks.SMOOTH_SANDSTONE);
        roof = Mix.of(Blocks.GREEN_TERRACOTTA);
        dark = Mix.of(Blocks.LIME_TERRACOTTA);
        cover = Mix.of(Blocks.BAMBOO_MOSAIC);
        light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        shaft = jamb = bamboo;
        beam = pale;
        foot = head = Blocks.BAMBOO_MOSAIC.defaultBlockState();
        frame = Blocks.BAMBOO_PLANKS.defaultBlockState();
        stand = Blocks.CHISELED_SANDSTONE.defaultBlockState();
        stair = step = Blocks.BAMBOO_STAIRS;
        slab = Blocks.BAMBOO_SLAB;
    }

    @Override
    public BlockState post(int bay, int v, int down) {
        return v % storey == 5 && down > 2 ? light : shaft;
    }

    /** A paper screen in every bay: two panes between slats, lit from behind. */
    @Override
    protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
        double t = Math.abs(c.t());
        if (h < 3 || h > 7 || t > 3) return null;
        boolean slat = h == 3 || h == 7 || t < 0.6 || t > 2.4;
        if (c.layer() == 0) return slat ? Blocks.STRIPPED_BAMBOO_BLOCK.defaultBlockState() : Sculpt.AIR;
        return c.layer() == 1 ? Blocks.WHITE_STAINED_GLASS.defaultBlockState() : h == 5 ? light : Blocks.WHITE_CONCRETE.defaultBlockState();
    }
}
