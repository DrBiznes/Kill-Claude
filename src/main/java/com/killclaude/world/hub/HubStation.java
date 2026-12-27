package com.killclaude.world.hub;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.study.Study;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The hub in both its states, and the old one it replaced. The green button by each arrival leads back here. */
@PlaygroundStation
public final class HubStation extends BasicStation {
    public HubStation() {
        super("hub", "THE HUB", District.PLOTS, 15, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("land_before", "Before", "renovated", player -> LandWalk.enter(player, false)),
                StationButton.action("win", "The first win", "then after", Hub::showWin),
                StationButton.action("land_after", "After", "Claude is saved", player -> LandWalk.enter(player, true)),
                StationButton.action("before", "The old hub", "before", player -> Hub.visit(player, HubLayout.OLD, false)),
                StationButton.action("after", "The old hub", "after", player -> Hub.visit(player, HubLayout.OLD, true)),
                StationButton.action("study", "Claude's study", "your settings", player -> study(player, false)),
                StationButton.action("study_example", "Claude's study", "made-up usage", player -> study(player, true)));
    }

    private static void study(ServerPlayer player, boolean example) {
        Study.expect(player, example);
        LandWalk.enter(player, true);
    }
}
