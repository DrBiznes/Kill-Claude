package com.killclaude.world.hub;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.world.hub.gate.GateCall;
import com.killclaude.world.hub.opening.Opening;
import com.killclaude.world.hub.study.Study;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The hub in both its states. The green button by each arrival leads back here. */
@PlaygroundStation
public final class HubStation extends BasicStation {
    public HubStation() {
        super("hub", "THE HUB", District.HUB, 10, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("opening", "The opening", "message and walk", player -> {
                    Opening.show(player);
                    LandWalk.enter(player, false);
                }),
                StationButton.action("quay", "The quay", "skip the message", player -> {
                    Opening.showQuay(player);
                    LandWalk.enter(player, false);
                }),
                StationButton.action("practice", "Practice chest", "open, read, take and stack", LandWalk::enterAtPractice),
                StationButton.action("goal_card", "The goal card", "wools, monument and bell", LandWalk::enterAtGoal),
                StationButton.action("land_before", "Before", "renovated", player -> LandWalk.enter(player, false)),
                StationButton.action("win", "The first win", "then after", Hub::showWin),
                StationButton.action("land_after", "After", "Claude is saved", player -> LandWalk.enter(player, true)),
                StationButton.action("square", "Town square", "the fountain", player -> OddPlaces.visit(player, "square", true)),
                StationButton.action("gate", "Start a run", "alone", player -> gate(List.of(), player)),
                StationButton.action("gate_party", "Start a run", "2 fake friends", player -> gate(List.of("Ben", "Cat"), player)),
                StationButton.action("study", "Claude's study", "your settings", player -> study(player, false)),
                StationButton.action("study_example", "Claude's study", "made-up usage", player -> study(player, true)));
    }

    private static void gate(List<String> friends, ServerPlayer player) {
        GateCall.pretend(friends);
        LandWalk.enterAtGate(player);
    }

    private static void study(ServerPlayer player, boolean example) {
        Study.expect(player, example);
        LandWalk.enter(player, true);
    }
}
