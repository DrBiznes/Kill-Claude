package com.killclaude.physics.deck;

import com.killclaude.KillClaude;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring of the decks that tip. */
public final class DeckModule {
    private DeckModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);

    /** Waxed planks: the one floor you slide on. Only a tipping deck is made of it, so its look is a promise. */
    public static final DeferredBlock<Block> PLANKS = BLOCKS.registerBlock("deck_planks", DeckPlanksBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
            .strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.BAMBOO_WOOD));

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
    }
}
