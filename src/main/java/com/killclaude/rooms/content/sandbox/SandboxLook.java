package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Space;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Packed sand, terracotta and acacia (STORY §4). Plain on purpose: a hidden branch has to be read, not admired (ROOM_KIT §3c). */
public class SandboxLook extends Look {
    /** Garbage Collection: the inside of a sandcastle, with holes where windows were meant to be. */
    public static final Look CASTLE = new SandboxLook() {
        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            if (Math.floorMod(c.bay() + floor, 2) == 1 || !arched(c.t(), h, 3, 7, 1.6)) return null;
            return c.layer() == 0 ? Blocks.AIR.defaultBlockState() : Blocks.BROWN_TERRACOTTA.defaultBlockState();
        }
    };

    /** Pull Request: a wall of drawers. Only the ones with an orange handle open. */
    public static final Look CABINET = new SandboxLook() {
        {
            body = Mix.of(Blocks.STRIPPED_ACACIA_WOOD);
            frieze = course = Mix.of(Blocks.TERRACOTTA);
        }

        @Override
        protected @Nullable BlockState bay(Space.Cell c, int h, int floor) {
            double t = Math.abs(c.t());
            int row = Math.floorMod(h - 1, 4);
            if (h == 0 || t > 3 || row == 3) return null;
            if (c.layer() == 0 && row == 1 && t < 0.6) return Blocks.BROWN_TERRACOTTA.defaultBlockState();
            return Blocks.ACACIA_PLANKS.defaultBlockState();
        }
    };

    /** High Noon: bare walls and a dark floor, because what counts there is the light on it. */
    public static final Look PLAIN = new SandboxLook() {
        {
            floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? Blocks.MUD_BRICKS : Blocks.PACKED_MUD).defaultBlockState();
        }
    };

    /** The Toy Chest: planks painted cream over a green board, like the inside of a toy box. */
    public static final Look TOYBOX = new SandboxLook() {
        {
            base = Mix.of(Blocks.GREEN_TERRACOTTA);
            course = frieze = Mix.of(Blocks.STRIPPED_OAK_WOOD);
            body = Mix.of(Blocks.BIRCH_PLANKS);
            floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 0 ? Blocks.OAK_PLANKS : Blocks.BIRCH_PLANKS).defaultBlockState();
            border = Mix.of(Blocks.OAK_PLANKS);
            ceiling = roof = Mix.of(Blocks.BIRCH_PLANKS);
            pier = Mix.of(Blocks.OAK_PLANKS);
            dark = Mix.of(Blocks.GREEN_TERRACOTTA);
            beam = shaft = jamb = Blocks.STRIPPED_OAK_WOOD.defaultBlockState();
            foot = head = frame = stand = Blocks.STRIPPED_OAK_WOOD.defaultBlockState();
        }
    };

    private SandboxLook() {
        trim = BuildingBlocks.SANDBOX;
        base = under = pier = Mix.of(Blocks.TERRACOTTA);
        body = Mix.of(BuildingBlocks.PANEL_SAND.get());
        course = Mix.of(Blocks.CUT_SANDSTONE);
        frieze = Mix.of(Blocks.CUT_SANDSTONE);
        rock = (x, y, z, seed, depth) -> (switch (Math.floorMod((int) Math.floor(y / 3.0 + Noise.at(seed + 5, x / 13.0, 0, z / 13.0) * 2.8), 5)) {
            case 0 -> Blocks.ORANGE_TERRACOTTA;
            case 2 -> Blocks.CUT_SANDSTONE;
            case 3 -> Blocks.TERRACOTTA;
            default -> Blocks.SANDSTONE;
        }).defaultBlockState();
        floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? Blocks.CUT_SANDSTONE : BuildingBlocks.PANEL_SAND.get()).defaultBlockState();
        border = dark = Mix.of(Blocks.TERRACOTTA);
        rim = Mix.of(Blocks.WHITE_CONCRETE);
        fill = Mix.of(Blocks.SANDSTONE);
        ceiling = Mix.of(Blocks.CUT_SANDSTONE);
        roof = Mix.of(Blocks.TERRACOTTA);
        cover = Mix.of(Blocks.TERRACOTTA);
        deck = Onb.DECK;
        deckRim = Mix.of(BuildingBlocks.HAZARD_STRIPE.get());
        light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
        beam = shaft = jamb = Blocks.STRIPPED_ACACIA_WOOD.defaultBlockState();
        foot = head = frame = Blocks.CHISELED_SANDSTONE.defaultBlockState();
        stand = Blocks.CHISELED_SANDSTONE.defaultBlockState();
        step = stair = Blocks.SMOOTH_SANDSTONE_STAIRS;
        slab = Blocks.SMOOTH_SANDSTONE_SLAB;
    }

    @Override
    public BlockState post(int bay, int v, int down) {
        return v % storey == 5 && down > 2 ? light : shaft;
    }
}
