package com.killclaude.playground;

import com.killclaude.playground.lab.EnemyLab;
import com.killclaude.playground.lab.PlayerSwitches;
import com.killclaude.playground.lab.TargetRange;
import com.killclaude.playground.lab.WeatherSwitch;
import com.killclaude.playground.menu.PlaygroundMenu;
import net.neoforged.bus.api.IEventBus;

/** Wires the playground in. All of it does nothing outside the playground dimension. */
public final class PlaygroundModule {
    private PlaygroundModule() {}

    public static void init(IEventBus gameBus) {
        PlaygroundMenu.register(gameBus);
        PlaygroundEntities.register(gameBus);
        gameBus.addListener(PlaygroundBuilder::onServerTick);
        PlayerSwitches.register(gameBus);
        EnemyLab.register(gameBus);
        com.killclaude.playground.lab.IntroLab.register(gameBus);
        TargetRange.register(gameBus);
        WeatherSwitch.register(gameBus);
        com.killclaude.playground.stations.HudStation.init();
    }
}
