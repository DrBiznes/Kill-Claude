package com.killclaude.rooms.content.parked.kraken;

import com.killclaude.layout.Layers;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.RunManager;
import java.util.List;
import java.util.Random;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;

/** The squid and the elevator, which no world has for now ({@link KrakenDeep}). Everybody in the game comes along. */
@PlaygroundStation
public final class KrakenStation extends BasicStation {
    public KrakenStation() {
        super("kraken_deep", "THE DEEP", District.WORLDS, 10 + 10 * Layers.ALL.size() + 4, Blocks.DARK_PRISMARINE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(StationButton.action("ride", "Ride it", "and the kraken", player -> {
            Component problem = RunManager.startRoute(player.server, player.server.getPlayerList().getPlayers(), List.of(KrakenDeep.ID), new Random().nextInt(1_000_000), null);
            if (problem != null) player.displayClientMessage(problem, true);
        }));
    }
}
