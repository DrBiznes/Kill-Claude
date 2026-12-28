package com.killclaude.combat.arsenal;

import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.shove.ShoveModule;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.combat.thrown.ThrownModule;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Wiring for our own weapons, grenades and spell items (docs/m1b/arsenal.md): the shared input path,
 * the delayed-hit queue, and the thrown and spell modules. Init after {@code CombatModule}.
 */
public final class ArsenalModule {
    private ArsenalModule() {}

    public static void init(IEventBus modBus) {
        ThrownModule.init(modBus);
        SpellModule.init(modBus);
        SummonModule.init(modBus);
        ShoveModule.init(modBus);
        ReplyModule.init(modBus);
        modBus.addListener(ArsenalModule::registerPayloads);
        modBus.addListener(ArsenalModule::addToCreativeTab);
        SpellModule.registerTriggers();

        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) ActionServer.tick(player);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> DelayedHits.tick());
        BiConsumer<PlayerEvent, Boolean> leave = (event, unused) -> {
            if (event.getEntity() instanceof ServerPlayer player) ActionServer.forget(player);
        };
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> leave.accept(e, true));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> leave.accept(e, true));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> leave.accept(e, true));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            ActionServer.clear();
            DelayedHits.clear();
            ThrownModule.clearLive();
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(ArsenalInputPayload.TYPE, ArsenalInputPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) ActionServer.onInput(payload, player);
                }));
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        BuiltInRegistries.ITEM.stream()
                .filter(item -> item instanceof ActionItem)
                .forEach(event::accept);
    }
}
