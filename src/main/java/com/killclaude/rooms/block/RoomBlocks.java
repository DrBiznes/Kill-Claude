package com.killclaude.rooms.block;

import com.killclaude.KillClaude;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks the level kit places. They look the same on every layer, so a player learns them once. */
public final class RoomBlocks {
    private RoomBlocks() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** What the Hookshot grips. The item finds it through the {@code killclaude:grapple_anchors} block tag. */
    public static final DeferredBlock<Block> GRAPPLE_ANCHOR = BLOCKS.registerSimpleBlock("grapple_anchor",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1.0f, 3600000.0f).sound(SoundType.COPPER).lightLevel(state -> 9));

    /** Holds the place of a wool on its stand. Not seen itself: the wool floats in it, turning. */
    public static final DeferredBlock<ClickBlock> WOOL_SPOT = BLOCKS.registerBlock("wool_spot", p -> new ClickBlock(p, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noOcclusion().lightLevel(state -> 12));

    /** A cell of an empty socket on the monument. */
    public static final DeferredBlock<ClickBlock> WOOL_SOCKET = BLOCKS.registerBlock("wool_socket", p -> new ClickBlock(p, true),
            BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(-1.0f, 3600000.0f).sound(SoundType.WOOL).noOcclusion().lightLevel(state -> 6));

    static {
        ITEMS.registerSimpleBlockItem(GRAPPLE_ANCHOR);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
