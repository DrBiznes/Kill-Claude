package com.killclaude.rooms.content.cache;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Cache's land, to walk from the playground before any run leads there. */
@PlaygroundStation
public final class CacheStation extends BasicStation {
    public CacheStation() {
        super("cache", "THE CACHE", District.PLOTS, 34, Blocks.DARK_PRISMARINE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("run", "Play it", "a whole run", "killclaude run start cache"),
                StationButton.command("moves", "Play it", "with every move", "killclaude run trial moves cache"),
                StationButton.command("loot", "Play it", "with 400 Tokens", "killclaude run trial loot cache"),
                StationButton.command("shop", "Play it", "in the boat", "killclaude run trial shop cache"),
                StationButton.command("finale", "The Collector", "ring the bell", "killclaude run trial finale cache"),
                StationButton.action("in", "Walk it", "the entry ledge", player -> CacheWalk.enter(player, "in")),
                StationButton.action("lagoon", "Walk it", "the lagoon", player -> CacheWalk.enter(player, "lagoon")),
                StationButton.action("shelf", "Walk it", "the high shelf", player -> CacheWalk.enter(player, "shelf")),
                StationButton.action("grotto", "Walk it", "the grotto", player -> CacheWalk.enter(player, "grotto")),
                StationButton.action("pump_house", "The Pump House", "from its door", player -> play(player, "branch/pump_house")),
                StationButton.action("pump_boss", "The Siphon", "the boss", player -> play(player, "pump_house")),
                StationButton.action("finders", "The Magpie", "the boss", player -> play(player, "finders_keepers")),
                StationButton.action("angler", "The Angler", "the boss", player -> play(player, "sonar")),
                StationButton.command("sonar", "Sonar", "sealed branch", "killclaude run branch sonar"),
                StationButton.command("collector", "The Collector", "boss only", "killclaude run boss finale_collector"));
    }

    private static void play(net.minecraft.server.level.ServerPlayer player, String at) {
        net.minecraft.network.chat.Component problem = com.killclaude.run.RunManager.start(
                player.server, player.server.getPlayerList().getPlayers(), Cache.ID, null, null, at);
        if (problem != null) player.displayClientMessage(problem, true);
    }
}
