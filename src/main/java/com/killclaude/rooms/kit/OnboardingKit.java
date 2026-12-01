package com.killclaude.rooms.kit;

import com.killclaude.rooms.kit.Frame.Rel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;

/**
 * Layer 1: a clean test lab inside a high plateau (ROOM_KIT §2d). White concrete and quartz, light
 * gray accents, sea-lantern panels. Motif: moss in the joints, which spreads as a wing goes deeper.
 */
public final class OnboardingKit extends LayerKit {
    private static final BlockState MOSS = Blocks.MOSS_BLOCK.defaultBlockState();

    @Override
    public void slots(SlotTable t) {
        t.put(Slot.WALL_MAIN, Mix.patches(Blocks.WHITE_CONCRETE, 6, Blocks.SMOOTH_QUARTZ, 3));
        t.put(Slot.WALL_BASE, Mix.of(Blocks.QUARTZ_BRICKS));
        t.put(Slot.WALL_ACCENT, Mix.of(Blocks.LIGHT_GRAY_CONCRETE));
        t.put(Slot.PILLAR, Mix.of(Blocks.QUARTZ_PILLAR));
        t.put(Slot.FLOOR_MAIN, Mix.of(Blocks.WHITE_CONCRETE));
        t.put(Slot.FLOOR_ALT, Mix.of(Blocks.SMOOTH_QUARTZ));
        t.put(Slot.FLOOR_EDGE, Mix.of(Blocks.LIGHT_GRAY_CONCRETE));
        t.put(Slot.PLATFORM, Mix.of(Blocks.SMOOTH_QUARTZ));
        t.put(Slot.RIM, Mix.of(Blocks.LIGHT_GRAY_CONCRETE));
        t.put(Slot.CEILING, Mix.of(Blocks.WHITE_CONCRETE));
        t.put(Slot.BEAM, Mix.of(Blocks.QUARTZ_BLOCK));
        t.put(Slot.GLASS, Mix.of(Blocks.WHITE_STAINED_GLASS));
        t.put(Slot.LIGHT, Mix.of(Blocks.SEA_LANTERN));
        t.put(Slot.METAL, Mix.of(Blocks.IRON_BARS));
        t.put(Slot.GROWTH, Mix.of(Blocks.MOSS_CARPET));
        t.put(Slot.BACKING, Mix.patches(Blocks.CALCITE, 4, Blocks.WHITE_TERRACOTTA, 2, Blocks.STONE, 3));
    }

    @Override
    public Block stairs() {
        return Blocks.SMOOTH_QUARTZ_STAIRS;
    }

    @Override
    public Block slab() {
        return Blocks.SMOOTH_QUARTZ_SLAB;
    }

    /** A lab is bright. */
    @Override
    public int lightFloor() {
        return 10;
    }

    /** By the capstone about a third of the ceiling panels are out. */
    @Override
    public double lightsOut(float depth) {
        return 0.35 * depth;
    }

    /** A chiseled block over the base and under the capital. */
    @Override
    public void pilaster(Frame f) {
        super.pilaster(f);
        if (f.h < 7) return;
        for (int u = 0; u < f.w; u++) {
            f.put(u, 1, 0, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
            f.put(u, f.h - 2, 0, Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        }
    }

    /** Moss climbs the bottom of the walls as the wing goes deeper. */
    @Override
    public void infill(Frame f, int u, int v, int d) {
        if (v <= 3 && f.roll(u, v, d, 11) < f.depth() * (0.8 - 0.2 * v)) f.put(u, v, d, MOSS);
        else f.put(u, v, d, Slot.WALL_MAIN);
    }

    /** Moss carpet where floor meets wall: a trace in a clean room, a border by the capstone. */
    @Override
    public void motif(Painter p, int x, int y, int z) {
        if (p.isAir(x, y, z) && p.roll(x, y, z, 13) < 0.03 + 0.45 * p.depth) p.set(x, y, z, Slot.GROWTH);
    }

    /** The window looks into a terrarium cut in the plateau rock. */
    @Override
    public void window(Frame f) {
        super.window(f);
        for (int u = 1; u < f.w - 1; u++) {
            f.put(u, 1, -2, MOSS);
            double roll = f.roll(u, 2, -2, 17);
            if (roll < 0.35) f.put(u, 2, -2, Blocks.AZALEA.defaultBlockState());
            else if (roll < 0.5 + 0.3 * f.depth()) f.put(u, 2, -2, Blocks.FLOWERING_AZALEA.defaultBlockState());
        }
    }

    /** Observation window: tinted glass, a dark booth, one lamp, and something watching. */
    @Override
    public void featureA(Frame f) {
        recess(f);
        for (int u = 1; u < f.w - 1; u++) {
            for (int v = 2; v <= 3; v++) {
                f.put(u, v, -1, Blocks.TINTED_GLASS.defaultBlockState());
                f.air(u, v, -2);
                f.put(u, v, -3, Blocks.GRAY_CONCRETE.defaultBlockState());
            }
        }
        f.put(1, 2, -2, Blocks.LANTERN.defaultBlockState());
        f.put(f.mid(), 3, -3, Blocks.OBSERVER.defaultBlockState().setValue(DirectionalBlock.FACING, f.dir(Rel.FRONT)));
    }

    /** Planter: a moss trough with azaleas under a grow-light. */
    @Override
    public void featureB(Frame f) {
        recess(f);
        for (int u = 1; u < f.w - 1; u++) {
            f.put(u, 1, 0, MOSS);
            boolean overgrown = f.roll(u, 2, 0, 19) < 0.4 + 0.6 * f.depth();
            if (u % 2 == 0 || overgrown) {
                f.put(u, 2, 0, (f.roll(u, 2, 0, 23) < 0.4 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA).defaultBlockState());
            }
        }
        f.put(f.mid(), f.h - 2, -1, Slot.GLASS);
        f.put(f.mid(), f.h - 2, -2, Slot.LIGHT);
    }

    // ---- Props: lab bench, chair, lockers, monitor bank, specimen planter, chamber sign, clutter ----

    @Override
    public int[] propSize(Roles.Prop role) {
        return switch (role) {
            case TABLE -> new int[] {3, 2, 2};
            case SEAT -> new int[] {1, 1, 1};
            case STORAGE -> new int[] {2, 1, 3};
            case MACHINE -> new int[] {2, 1, 2};
            case GREENERY -> new int[] {1, 1, 2};
            case SIGNAGE -> new int[] {1, 1, 1};
            case CLUTTER -> new int[] {1, 1, 2};
        };
    }

    @Override
    public void prop(Roles.Prop role, Frame f) {
        switch (role) {
            case TABLE -> {
                for (int u = 0; u < 3; u++) f.slab(u, 0, 0, true);
                f.put(0, 1, 0, Blocks.POTTED_AZALEA.defaultBlockState());
                f.put(2, 1, 0, Blocks.END_ROD.defaultBlockState());
                f.stairs(1, 0, 1, Rel.FRONT, false);
            }
            case SEAT -> f.stairs(0, 0, 0, Rel.BACK, false);
            case STORAGE -> {
                for (int u = 0; u < 2; u++) {
                    f.put(u, 0, 0, Blocks.IRON_BLOCK.defaultBlockState());
                    f.put(u, 1, 0, Blocks.IRON_BLOCK.defaultBlockState());
                    f.slab(u, 2, 0, false);
                }
            }
            case MACHINE -> {
                for (int u = 0; u < 2; u++) {
                    f.put(u, 0, 0, Blocks.IRON_BLOCK.defaultBlockState());
                    f.put(u, 1, 0, Blocks.TINTED_GLASS.defaultBlockState());
                }
            }
            case GREENERY -> {
                f.put(0, 0, 0, MOSS);
                f.put(0, 1, 0, Blocks.FLOWERING_AZALEA.defaultBlockState());
            }
            case SIGNAGE -> {
                f.put(0, 0, 0, Blocks.BIRCH_SIGN.defaultBlockState()
                        .setValue(StandingSignBlock.ROTATION, RotationSegment.convertToSegment(f.dir(Rel.FRONT))));
                f.blockEntity(0, 0, 0, signText("killclaude.room.sign.chamber"));
            }
            case CLUTTER -> {
                f.put(0, 0, 0, Blocks.QUARTZ_PILLAR.defaultBlockState());
                f.put(0, 1, 0, Blocks.WHITE_CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, 3));
            }
        }
    }

    /** Sign data with one translated line on the front, waxed so it can't be edited. */
    static CompoundTag signText(String translationKey) {
        CompoundTag tag = new CompoundTag();
        tag.put("front_text", side("{\"translate\":\"" + translationKey + "\"}"));
        tag.put("back_text", side("\"\""));
        tag.putBoolean("is_waxed", true);
        return tag;
    }

    private static CompoundTag side(String secondLine) {
        ListTag messages = new ListTag();
        messages.add(StringTag.valueOf("\"\""));
        messages.add(StringTag.valueOf(secondLine));
        messages.add(StringTag.valueOf("\"\""));
        messages.add(StringTag.valueOf("\"\""));
        CompoundTag side = new CompoundTag();
        side.put("messages", messages);
        side.putString("color", "black");
        side.putBoolean("has_glowing_text", false);
        return side;
    }
}
