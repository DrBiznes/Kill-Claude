package com.killclaude.watch;

import com.killclaude.dev.StandIn;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Spectating, also for somebody alone. The bench itself is in the hub, by the gate. */
@PlaygroundStation
public final class WatchStation extends BasicStation {
    public WatchStation() {
        super("watching", "WATCHING", District.PLOTS, 16, Blocks.LIGHT_GRAY_TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("stand_in", "Watch a run", "with a stand-in", WatchStation::watch),
                StationButton.action("choose", "Only watch", "again to play", Watchers::toggle));
    }

    private static void watch(ServerPlayer player) {
        Component problem = StandIn.play(player);
        if (problem != null) player.displayClientMessage(problem, true);
    }
}
