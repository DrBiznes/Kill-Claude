package com.killclaude.subagent;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** A lost Subagent with each of its tasks, in both worlds. What you find goes to the playground's copy of the ranch. */
@PlaygroundStation
public final class LostStation extends BasicStation {
    public LostStation() {
        super("lost", "A LOST ONE", District.WORLDS, 62, Blocks.LIGHT_BLUE_TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("count", "Flowers", "The Terraces", player -> go(player, "terraces", Lost.Task.COUNT)),
                StationButton.action("letter", "A letter", "The Terraces", player -> go(player, "terraces", Lost.Task.LETTER)),
                StationButton.action("wait", "Waiting", "The Terraces", player -> go(player, "terraces", Lost.Task.WAIT)),
                StationButton.action("sand_count", "Flowers", "The Sandbox", player -> go(player, "sandbox", Lost.Task.COUNT)),
                StationButton.action("sand_letter", "A letter", "The Sandbox", player -> go(player, "sandbox", Lost.Task.LETTER)),
                StationButton.action("sand_wait", "Waiting", "The Sandbox", player -> go(player, "sandbox", Lost.Task.WAIT)));
    }

    private static void go(ServerPlayer player, String layer, Lost.Task task) {
        Lost.order(task);
        Component problem = RunManager.startTrial(player.server, player.server.getPlayerList().getPlayers(), layer, null, Run.Trial.NONE);
        if (problem == null) return;
        Lost.order(null);
        player.displayClientMessage(problem, true);
    }
}
