package com.killclaude.playground.lab;

import com.killclaude.net.KcNetwork;
import com.killclaude.net.WeatherPayload;
import com.killclaude.playground.StationButton;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** The button that holds the layers' weather still, for everybody (docs/SKIES.md §6). It is as it comes again after a restart. */
public final class WeatherSwitch {
    private WeatherSwitch() {}

    private static volatile WeatherPayload.Mode now = WeatherPayload.Mode.NATURAL;

    public static void register(IEventBus gameBus) {
        gameBus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (now != WeatherPayload.Mode.NATURAL && event.getEntity() instanceof ServerPlayer player) KcNetwork.sendToPlayer(player, new WeatherPayload(now));
        });
        gameBus.addListener((ServerStoppedEvent event) -> now = WeatherPayload.Mode.NATURAL);
    }

    public static StationButton button() {
        return StationButton.toggle("weather", "Weather", () -> now.label, player -> {
            now = now.next();
            for (ServerPlayer each : player.server.getPlayerList().getPlayers()) KcNetwork.sendToPlayer(each, new WeatherPayload(now));
        });
    }
}
