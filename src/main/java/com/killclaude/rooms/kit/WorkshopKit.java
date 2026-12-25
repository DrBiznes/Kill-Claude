package com.killclaude.rooms.kit;

import com.killclaude.rooms.kit.Frame.Rel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;

/**
 * The Workshop (GAME_DESIGN §2.4): copper, deepslate and timber. <b>A greybox</b> (ROOM_KIT §12
 * step 6): it exists to prove that a room re-skins without playing differently, not to look
 * finished. Copper frames around deepslate panels, copper grates for glass, copper bulbs for
 * light. Motif: sawdust along the walls. Depth: the brickwork cracks.
 */
public final class WorkshopKit extends LayerKit {
    private static final BlockState GRATE = Blocks.WAXED_COPPER_GRATE.defaultBlockState();
    private static final BlockState LOG = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();

    @Override
    public void slots(SlotTable t) {
        // Waxed copper only: plain copper weathers in a live world and the room would change under the players.
        t.put(Slot.WALL_MAIN, Mix.patches(Blocks.DEEPSLATE_BRICKS, 6, Blocks.DEEPSLATE_TILES, 3));
        t.put(Slot.WALL_BASE, Mix.of(Blocks.WAXED_CUT_COPPER));
        t.put(Slot.WALL_ACCENT, Mix.of(Blocks.WAXED_EXPOSED_COPPER));
        t.put(Slot.PILLAR, Mix.of(LOG));
        t.put(Slot.FLOOR_MAIN, Mix.of(Blocks.POLISHED_DEEPSLATE));
        t.put(Slot.FLOOR_ALT, Mix.of(Blocks.DEEPSLATE_TILES));
        t.put(Slot.FLOOR_EDGE, Mix.of(Blocks.WAXED_CUT_COPPER));
        t.put(Slot.PLATFORM, Mix.of(Blocks.SPRUCE_PLANKS));
        t.put(Slot.RIM, Mix.of(Blocks.WAXED_EXPOSED_CUT_COPPER));
        t.put(Slot.CEILING, Mix.of(Blocks.DEEPSLATE_TILES));
        t.put(Slot.BEAM, Mix.of(Blocks.SPRUCE_PLANKS));
        t.put(Slot.GLASS, Mix.of(GRATE));
        // A copper bulb keeps its light without power; a redstone lamp would go out on the first block update.
        t.put(Slot.LIGHT, Mix.of(Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, true)));
        t.put(Slot.METAL, Mix.of(Blocks.IRON_BARS));
        t.put(Slot.GROWTH, Mix.of(Blocks.BROWN_CARPET));
        t.put(Slot.BACKING, Mix.patches(Blocks.DEEPSLATE, 4, Blocks.COBBLED_DEEPSLATE, 2, Blocks.TUFF, 3));
    }

    @Override
    public Block stairs() {
        return Blocks.WAXED_CUT_COPPER_STAIRS;
    }

    @Override
    public Block slab() {
        return Blocks.WAXED_CUT_COPPER_SLAB;
    }

    /** Dimmer than the lab. */
    @Override
    public int lightFloor() {
        return 8;
    }

    @Override
    public double lightsOut(float depth) {
        return 0.25 * depth;
    }

    /** A chiseled copper block over the base and under the capital. */
    @Override
    public void pilaster(Frame f) {
        super.pilaster(f);
        if (f.h < 7) return;
        for (int u = 0; u < f.w; u++) {
            f.put(u, 1, 0, Blocks.WAXED_CHISELED_COPPER.defaultBlockState());
            f.put(u, f.h - 2, 0, Blocks.WAXED_CHISELED_COPPER.defaultBlockState());
        }
    }

    /** The brickwork cracks as the wing goes deeper. */
    @Override
    public void infill(Frame f, int u, int v, int d) {
        if (f.roll(u, v, d, 11) < 0.35 * f.depth()) f.put(u, v, d, Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState());
        else f.put(u, v, d, Slot.WALL_MAIN);
    }

    /** The window is a grate over a machine pit: a copper bed with pistons and rods on it. */
    @Override
    public void window(Frame f) {
        super.window(f);
        for (int u = 1; u < f.w - 1; u++) {
            f.put(u, 1, -2, Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
            double roll = f.roll(u, 2, -2, 17);
            if (roll < 0.4) f.put(u, 2, -2, Blocks.PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP));
            else if (roll < 0.7) f.put(u, 2, -2, Blocks.LIGHTNING_ROD.defaultBlockState());
        }
    }

    /** Forge mouth: a grate with a glow behind it. Collides like a plain panel. */
    @Override
    public void featureA(Frame f) {
        recess(f);
        for (int u = 1; u < f.w - 1; u++) {
            for (int v = 2; v <= 3; v++) {
                f.put(u, v, -1, GRATE);
                f.air(u, v, -2);
                f.put(u, v, -3, (v == 2 ? Blocks.MAGMA_BLOCK : Blocks.DEEPSLATE_TILES).defaultBlockState());
            }
        }
    }

    /** Workbench: a timber bench with copper stock on it. */
    @Override
    protected BlockState shelf(Frame f, int u) {
        Direction along = f.dir(Rel.RIGHT);
        return LOG.setValue(RotatedPillarBlock.AXIS, along.getAxis());
    }

    @Override
    protected BlockState shelfTop(Frame f, int u) {
        return (f.roll(u, 2, 0, 23) < 0.4 ? Blocks.WAXED_CHISELED_COPPER : Blocks.WAXED_COPPER_BLOCK).defaultBlockState();
    }

    // ---- Props: bench, stool, parts shelf, press, a pot plant, bay sign, clutter. Greybox. ----
    // Each keeps the collision of its mould in LayerKit.prop.

    @Override
    public void prop(Roles.Prop role, Frame f) {
        switch (role) {
            case TABLE -> {
                for (int u = 0; u < 3; u++) f.slab(u, 0, 0, true);
                f.put(0, 1, 0, Blocks.FLOWER_POT.defaultBlockState());
                f.put(2, 1, 0, Blocks.LIGHTNING_ROD.defaultBlockState());
                f.stairs(1, 0, 1, Rel.FRONT, false);
            }
            case SEAT -> f.stairs(0, 0, 0, Rel.BACK, false);
            case STORAGE -> {
                for (int u = 0; u < 2; u++) {
                    f.put(u, 0, 0, Blocks.SPRUCE_PLANKS.defaultBlockState());
                    f.put(u, 1, 0, Blocks.WAXED_CHISELED_COPPER.defaultBlockState());
                    f.slab(u, 2, 0, false);
                }
            }
            case MACHINE -> {
                for (int u = 0; u < 2; u++) {
                    f.put(u, 0, 0, Blocks.PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP));
                    f.put(u, 1, 0, GRATE);
                }
            }
            case GREENERY -> {
                f.put(0, 0, 0, LOG);
                f.put(0, 1, 0, Blocks.POTTED_FERN.defaultBlockState());
            }
            case SIGNAGE -> {
                f.put(0, 0, 0, Blocks.SPRUCE_SIGN.defaultBlockState()
                        .setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(f.dir(Rel.FRONT))));
                f.blockEntity(0, 0, 0, OnboardingKit.signText("killclaude.room.sign.workshop"));
            }
            case CLUTTER -> {
                f.put(0, 0, 0, Blocks.WAXED_CUT_COPPER.defaultBlockState());
                f.put(0, 1, 0, Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3));
            }
        }
    }
}
