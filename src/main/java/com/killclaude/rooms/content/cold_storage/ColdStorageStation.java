package com.killclaude.rooms.content.cold_storage;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Cold Storage's land, branches, and finale, to walk on or play from the playground. */
@PlaygroundStation
public final class ColdStorageStation extends BasicStation {
    public ColdStorageStation() {
        super("cold_storage", "COLD STORAGE", District.PLOTS, 16, Blocks.PACKED_ICE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("run", "Play it", "a whole run", "killclaude run start cold_storage"),
                StationButton.command("finale", "The Thermostat", "ring the bell", "killclaude run trial finale cold_storage"),
                StationButton.action("in", "Walk it", "the way in", player -> ColdStorageWalk.enter(player, "in")),
                StationButton.action("lake", "Walk it", "the lake", player -> ColdStorageWalk.enter(player, "lake")),
                StationButton.action("ship", "Walk it", "the icebreaker", player -> ColdStorageWalk.enter(player, "ship")),
                StationButton.action("glacier", "Walk it", "the glacier", player -> ColdStorageWalk.enter(player, "glacier")),
                StationButton.command("loot", "Play it", "with 400 Tokens", "killclaude run trial loot cold_storage"),
                StationButton.command("shop", "Play it", "in the hut", "killclaude run trial shop cold_storage"),
                StationButton.command("moves", "Secrets", "all moves", "killclaude run trial moves cold_storage"),
                StationButton.action("curling", "Curling", "on the lake", player -> play(player, "place/curling")),
                StationButton.action("sled", "The sled run", "up the glacier", player -> play(player, "place/sled")),
                StationButton.action("globe", "The Snow Globe", "from its door", player -> play(player, "branch/snow_globe")),
                StationButton.action("skater", "The Skater", "the boss", player -> play(player, "snow_globe")),
                StationButton.action("rink", "The Rink", "the boss", player -> play(player, "rink")),
                StationButton.action("thaw", "Thaw", "the boss", player -> play(player, "thaw")),
                StationButton.action("thaw_in", "Thaw", "from its door", player -> play(player, "branch/thaw")));
    }

    private static void play(ServerPlayer player, String at) {
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), "cold_storage", null, null, at);
        if (problem != null) player.displayClientMessage(problem, true);
    }
}
