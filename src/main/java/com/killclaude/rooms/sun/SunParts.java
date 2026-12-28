package com.killclaude.rooms.sun;

import com.killclaude.KillClaude;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The blocks of this package (art/blocks/sun_blocks.py). */
public final class SunParts {
    private SunParts() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** A floor the sun is on: it burns to stand here. */
    public static final DeferredBlock<Block> FLOOR_LIT = BLOCKS.registerSimpleBlock("sun_floor", floor().lightLevel(state -> 13));
    /** A floor the sun is about to be on. */
    public static final DeferredBlock<Block> FLOOR_WARM = BLOCKS.registerSimpleBlock("sun_floor_warm", floor().lightLevel(state -> 6));
    public static final DeferredBlock<MirrorBlock> MIRROR = BLOCKS.registerBlock("sun_mirror", MirrorBlock::new, solid().noOcclusion().forceSolidOn().lightLevel(state -> state.getValue(MirrorBlock.LIT) ? 12 : 0));
    public static final DeferredBlock<SunSwitchBlock> SWITCH = BLOCKS.registerBlock("sun_switch", SunSwitchBlock::new, solid().noOcclusion().forceSolidOn().lightLevel(state -> state.getValue(SunSwitchBlock.READY) ? 10 : 0));
    /** The light itself, only ever shown stretched, by a display: brightest at its top. */
    public static final DeferredBlock<Block> SHAFT = BLOCKS.registerSimpleBlock("sun_shaft", BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().noCollission());
    /** The same lying down. */
    public static final DeferredBlock<Block> BEAM = BLOCKS.registerSimpleBlock("sun_beam", BlockBehaviour.Properties.of().strength(-1.0f, 3600000.0f).noLootTable().noOcclusion().noCollission());

    static {
        for (var block : java.util.List.of(FLOOR_LIT, FLOOR_WARM, MIRROR, SWITCH)) ITEMS.registerSimpleBlockItem(block);
    }

    private static BlockBehaviour.Properties floor() {
        return solid().mapColor(MapColor.SAND).sound(SoundType.STONE);
    }

    private static BlockBehaviour.Properties solid() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.COPPER);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
