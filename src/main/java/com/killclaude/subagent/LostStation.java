package com.killclaude.subagent;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.subagent.quest.Quest;
import com.killclaude.subagent.quest.Quests;
import java.util.stream.Stream;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** A lost Subagent with the task of each world, in that world. What you find goes to the playground's copy of the ranch. */
@PlaygroundStation
public final class LostStation extends BasicStation {
    public LostStation() {
        super("lost", "A LOST ONE", District.WORLDS, 62, Blocks.LIGHT_BLUE_TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> old = List.of(
                StationButton.action("count", "Flowers", "The Terraces", player -> go(player, "terraces", Lost.Task.COUNT)),
                StationButton.action("castle", "A sandcastle", "The Sandbox", player -> go(player, "sandbox", Lost.Task.CASTLE)),
                StationButton.action("letter", "A letter", "The Frontier", player -> go(player, "frontier", Lost.Task.LETTER)),
                StationButton.action("fires", "Five fires", "Cold Storage", player -> go(player, "cold_storage", Lost.Task.FIRES)),
                StationButton.action("echo", "A tune", "no world's yet", player -> go(player, "cold_storage", Lost.Task.ECHO)),
                StationButton.action("wait", "Waiting", "Fine Print", player -> go(player, "fine_print", Lost.Task.WAIT)));
        return Stream.concat(Quests.ALL.stream().filter(Quest::ready)
                .map(one -> StationButton.action("quest_" + one.kind().id(), one.kind().id().replace('_', ' ') + " quest", one.world(), player -> quest(player, one))), old.stream()).toList();
    }

    private static void quest(ServerPlayer player, Quest quest) {
        Lost.orderQuest(quest.kind());
        Component problem = RunManager.startTrial(player.server, player.server.getPlayerList().getPlayers(), quest.world(), null, Run.Trial.NONE);
        if (problem == null) return;
        Lost.orderQuest(null);
        player.displayClientMessage(problem, true);
    }

    private static void go(ServerPlayer player, String layer, Lost.Task task) {
        Lost.order(task);
        Component problem = RunManager.startTrial(player.server, player.server.getPlayerList().getPlayers(), layer, null, Run.Trial.NONE);
        if (problem == null) return;
        Lost.order(null);
        player.displayClientMessage(problem, true);
    }
}
