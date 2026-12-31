package com.killclaude.rooms.content.sandbox.hidden.toy_chest;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import com.killclaude.rooms.content.sandbox.SandboxLayer;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The Toy Chest's marble room without the rooms before it, and Jack from each of his rounds. */
@PlaygroundStation
public final class ToyChestStation extends BasicStation {
    public ToyChestStation() {
        super("toy_chest_rooms", "TOY CHEST", District.WORLDS, WorldStation.order(SandboxLayer.LAYER) + 2, Blocks.GREEN_WOOL);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        out.add(StationButton.action("marbles", "The marble room", "holes in the floor", player -> start(player, 0)));
        for (int round = 1; round <= 3; round++) {
            int which = round;
            out.add(StationButton.action("jack_" + round, "Jack: round " + round, new String[] {"two hits", "three hits, and a lid", "four hits, and wheels"}[round - 1], player -> start(player, which)));
        }
        return out;
    }

    /** @param round of Jack, or 0 for the marble room */
    public static void start(ServerPlayer player, int round) {
        String where = round == 0 ? "branch/toy_chest@umbrella" : "toy_chest@" + round;
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), SandboxLayer.LAYER.maps().getFirst(), null, null, where);
        if (problem != null) player.displayClientMessage(problem, true);
    }
}
