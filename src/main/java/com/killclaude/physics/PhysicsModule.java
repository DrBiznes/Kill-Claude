package com.killclaude.physics;

import com.killclaude.KillClaude;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wires the physics module's listeners and registers its one item. Called from the mod constructor. */
public final class PhysicsModule {
    private PhysicsModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    public static final DeferredItem<ToolUseItem> TOOL_USE = ITEMS.register("tool_use",
            () -> new ToolUseItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.COMBAT) event.accept(TOOL_USE);
        });
        PhysicsRegistry.register(NeoForge.EVENT_BUS);
        KinematicMover.register(NeoForge.EVENT_BUS);
        // After the platforms: a held body on a moving deck is steered from where the deck has just been put.
        SableBridge.onPrePhysicsTick(GrabController::physicsTick);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                PlayerPush.tick(level);
                PhysicsDamage.tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            GrabController.clear();
            PhysicsDamage.clear();
            PlayerPush.clear();
        });
    }
}
