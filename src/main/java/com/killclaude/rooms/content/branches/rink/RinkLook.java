package com.killclaude.rooms.content.branches.rink;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Space;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Cold Storage's ice-hall look (docs/layers/cold_storage/README.md §1, §4c; ROOM_KIT §3c):
 * spruce timber frame, crisp white rink boards with a brick-red kick/dasher stripe, warm froglights
 * and lanterns so night is never dark (light >= 10), and plain bays so sliding reads first.
 */
final class RinkLook extends Look {
    static final Look HALL = new RinkLook();

    private RinkLook() {
        // Low rink boards at the base (white + brick red accent), pale spruce/snow above.
        base = Mix.of(Blocks.WHITE_CONCRETE);
        course = Mix.of(Blocks.BRICKS);
        body = Mix.of(Blocks.SPRUCE_PLANKS);
        frieze = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
        rock = Mix.of(Blocks.PACKED_ICE);
        pier = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
        under = Mix.of(Blocks.SPRUCE_PLANKS);
        fill = Mix.of(Blocks.SNOW_BLOCK);
        // Default non-ice floor is clean snow (grip); clear ice lanes/rinks are painted explicitly with PACKED_ICE.
        floor = Mix.of(Blocks.SNOW_BLOCK);
        border = Mix.of(Blocks.SPRUCE_PLANKS);
        rim = Mix.of(Blocks.BRICKS);
        dark = Mix.of(Blocks.POLISHED_DEEPSLATE);
        cover = Mix.of(Blocks.BRICKS);
        deck = Onb.DECK;
        deckRim = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
        ceiling = Mix.of(Blocks.SPRUCE_PLANKS);
        roof = Mix.of(Blocks.DARK_OAK_PLANKS);
        // Warm lights only (Rule 3: cold white lamps are Grok's).
        light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        beam = shaft = jamb = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
        foot = head = frame = Blocks.SPRUCE_PLANKS.defaultBlockState();
        stand = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        glass = Blocks.WHITE_STAINED_GLASS.defaultBlockState();
        hanging = Blocks.LANTERN.defaultBlockState();
        step = stair = Blocks.SPRUCE_STAIRS;
        slab = Blocks.SPRUCE_SLAB;
    }

    @Override
    public BlockState post(int bay, int v, int down) {
        return v % 6 == 4 && down > 1 ? light : shaft;
    }

    /** Warm clerestory panels high in each bay so the hall stays bright (light >= 10) without clutter. */
    @Override
    protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
        double t = Math.abs(c.t());
        if (h < 5 || h > 7 || t > 2.2) return null;
        if (c.layer() == 0) return Sculpt.AIR;
        return c.layer() == 1 ? glass : light;
    }
}
