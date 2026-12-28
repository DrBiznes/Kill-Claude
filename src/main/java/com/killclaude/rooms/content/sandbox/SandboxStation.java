package com.killclaude.rooms.content.sandbox;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Layer 2's land, to walk on or to play, before any run leads there. */
@PlaygroundStation
public final class SandboxStation extends BasicStation {
    public SandboxStation() {
        super("sandbox", "THE SANDBOX", District.PLOTS, 15, Blocks.SMOOTH_SANDSTONE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("run", "Play it", "a whole run", "killclaude run start sandbox"),
                StationButton.command("finale", "King of the Castle", "ring the bell", "killclaude run trial finale sandbox"),
                StationButton.action("in", "Walk it", "the way in", player -> SandboxWalk.enter(player, "in")),
                StationButton.action("canyon", "Walk it", "the canyon", player -> SandboxWalk.enter(player, "canyon")),
                StationButton.action("castle", "Walk it", "the castle", player -> SandboxWalk.enter(player, "castle")),
                StationButton.action("dunes", "Walk it", "the dunes", player -> SandboxWalk.enter(player, "dunes")),
                StationButton.command("loot", "Play it", "with 400 Tokens", "killclaude run trial loot sandbox"),
                StationButton.command("shop", "Play it", "in the bucket", "killclaude run trial shop sandbox"),
                StationButton.command("moves", "Play it", "with every move", "killclaude run trial moves sandbox"),
                // From the door, and straight to the last fight.
                StationButton.action("hourglass", "The Hourglass", "from its door", player -> play(player, "branch/hourglass")),
                StationButton.action("hourglass_top", "The Egg Timer", "the boss", player -> play(player, "hourglass")),
                StationButton.action("toy_boat", "The Toy Boat", "from its door", player -> play(player, "branch/toy_boat")),
                StationButton.action("toy_boat_deck", "The Skipper", "the boss", player -> play(player, "toy_boat")));
    }

    /** Everyone comes along, as with a branch of The Terraces. */
    private static void play(ServerPlayer player, String at) {
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), "sandbox", null, null, at);
        if (problem != null) player.displayClientMessage(problem, true);
    }
}
