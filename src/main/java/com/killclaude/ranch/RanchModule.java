package com.killclaude.ranch;

import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.life.LifeModule;
import com.killclaude.ranch.food.FoodModule;
import com.killclaude.ranch.play.PlayModule;
import com.killclaude.ranch.sewing.SewingModule;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Wires the ranch. Each of its three sides wires itself in its own module. */
public final class RanchModule {
    private RanchModule() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            event.registrar(KcNetwork.VERSION).playToServer(Builder.Buy.TYPE, Builder.Buy.CODEC, (payload, ctx) -> {
                if (ctx.player() instanceof ServerPlayer player) Builder.clicked(player, payload);
            });
            RanchLook.register(event.registrar(KcNetwork.VERSION));
        });
        Materials.init();
        Boosts.init(NeoForge.EVENT_BUS);
        RanchLook.init(NeoForge.EVENT_BUS);
        PlayModule.init(modBus);
        FoodModule.init(modBus);
        SewingModule.init(modBus);
        LifeModule.init(modBus);
    }
}
