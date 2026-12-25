package com.killclaude.combat.loot;

import com.killclaude.KillClaude;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.world.item.BlockItem;

/** Registers the Reroll Shrine, and weapon loot ({@link WeaponLoot}) with the run's loot rolls. */
public final class WeaponLootModule {
    private WeaponLootModule() {}

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredBlock<Block> REROLL_SHRINE = BLOCKS.register("reroll_shrine",
            () -> new RerollShrine.ShrineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.LODESTONE).lightLevel(state -> 10)));
    public static final DeferredItem<BlockItem> REROLL_SHRINE_ITEM = ITEMS.registerSimpleBlockItem(REROLL_SHRINE);

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        WeaponLoot.register();
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> RerollShrine.clear());
    }
}
