package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** What The Sandbox's two toys are made of (docs/layers/sandbox/BRANCHES.md). None of the colours a fight needs is in them. */
public final class ToyLooks {
    private ToyLooks() {}

    private abstract static class Toy extends Look {
        Toy(Block planks, Block logs, Block stairs, Block slabs) {
            beam = shaft = jamb = logs.defaultBlockState();
            head = foot = frame = planks.defaultBlockState();
            stair = step = stairs;
            slab = slabs;
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            stand = Blocks.CHISELED_SANDSTONE.defaultBlockState();
            trim = BuildingBlocks.SANDBOX;
            deck = Onb.DECK;
            deckRim = Mix.of(BuildingBlocks.HAZARD_STRIPE.get());
            glass = Blocks.GLASS.defaultBlockState();
        }
    }

    /** The Hourglass: turned dark oak, brass fittings, clear glass, and pale stone where the sand rubs. */
    public static final Look HOURGLASS = new Toy(Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_DARK_OAK_WOOD, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB) {
        {
            body = Mix.of(Blocks.SMOOTH_SANDSTONE);
            base = under = pier = Mix.of(Blocks.DARK_OAK_PLANKS);
            course = frieze = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 5) == 0 || Math.floorMod(z, 5) == 0 ? Blocks.CUT_SANDSTONE : BuildingBlocks.PANEL_SAND.get()).defaultBlockState();
            border = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            rim = Mix.of(BuildingBlocks.PANEL_BRASS.get());
            fill = ceiling = roof = dark = Mix.of(Blocks.DARK_OAK_PLANKS);
        }
    };

    /** The Toy Boat: painted white boards, birch trim, brass, and spruce below deck. Its red stays on the outside of the hull. */
    public static final Look BOAT = new Toy(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB) {
        {
            body = Mix.of(BuildingBlocks.CLAPBOARD_WHITE.get());
            base = under = pier = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            course = frieze = Mix.of(Blocks.WHITE_CONCRETE);
            floor = (x, y, z, seed, depth) -> (Math.floorMod(z, 3) == 0 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.BIRCH_PLANKS).defaultBlockState();
            border = Mix.of(Blocks.STRIPPED_SPRUCE_WOOD);
            rim = Mix.of(Blocks.WHITE_CONCRETE);
            fill = ceiling = roof = dark = Mix.of(Blocks.SPRUCE_PLANKS);
        }
    };
}
