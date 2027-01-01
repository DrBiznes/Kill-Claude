package com.killclaude.world.hub.host;

import com.killclaude.playground.BasicStation;
import com.killclaude.layout.Layers;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Claude in the hub: each button leads to him at another chore. The green button at the landing leads back. */
@PlaygroundStation
public final class HostStation extends BasicStation {
    public HostStation() {
        super("host", "WALKING CLAUDE", District.HUB, 21, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Chore chore : List.of(Chore.BUILDING, Chore.WATCHING, Chore.FISHING, Chore.GARDENING, Chore.READING, Chore.RESTING, Chore.TINKERING, Chore.FEEDING, Chore.TRAINING))
            out.add(StationButton.action(chore.id(), "He is " + chore.id(), "after", player -> HubClaude.visit(player, chore, true)));
        out.add(StationButton.action("mending", "He is mending", "before", player -> HubClaude.visit(player, Chore.MENDING, false)));
        out.add(StationButton.action("asking", "He asks around", "the Old Town, before", player -> HubClaude.visit(player, Chore.ASKING, false)));
        out.add(StationButton.action("bell", "Ring for him", "at the gate", player -> HubClaude.visit(player, Chore.SORTING, true)));
        out.add(StationButton.action("along", "He comes along", "The Terraces", player -> along(player, "terraces")));
        for (List<String> worlds : Layers.ROUTE) for (String world : worlds) {
            String title = Layers.get(world).title().getString();
            out.add(StationButton.action(world.equals("terraces") ? "first" : "first_" + world, "First time here", title, player -> {
                player.server.getPlayerList().getPlayers().forEach(com.killclaude.world.hub.opening.Opening::showArrival);
                along(player, world);
            }));
            for (String scene : List.of("a", "b")) {
                out.add(StationButton.action("keeper_" + world + "_" + scene, "A Keeper comes out", title + (scene.equals("a") ? " A" : " B"), player -> {
                    Component problem = RunManager.previewKeeper(player.server, player.server.getPlayerList().getPlayers(), world, scene.equals("b"));
                    if (problem != null) player.sendSystemMessage(problem);
                }));
            }
        }
        out.add(StationButton.action("along_2", "He comes along", "The Sandbox", player -> along(player, "sandbox")));
        out.add(StationButton.action("won", "Back from a run", "won", player -> back(player, Run.Outcome.WON, true)));
        out.add(StationButton.action("lost", "Back from a run", "lost", player -> back(player, Run.Outcome.WIPED, false)));
        return out;
    }

    private static void along(ServerPlayer player, String map) {
        Component problem = RunManager.start(player.server, player.server.getPlayerList().getPlayers(), map, null, null);
        if (problem != null) player.sendSystemMessage(problem);
    }

    private static void back(ServerPlayer player, Run.Outcome how, boolean after) {
        HubClaude.pretend(how);
        com.killclaude.world.hub.Hub.toLand(player, after);
    }
}
