package com.killclaude.world.hub.host;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.run.Run;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Claude in the hub: each button leads to him at another chore. The green button at the landing leads back. */
@PlaygroundStation
public final class HostStation extends BasicStation {
    public HostStation() {
        super("host", "WALKING CLAUDE", District.PLOTS, 23, Blocks.TERRACOTTA);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Chore chore : List.of(Chore.BUILDING, Chore.WATCHING, Chore.FISHING, Chore.GARDENING, Chore.READING, Chore.RESTING, Chore.TINKERING, Chore.FEEDING, Chore.TRAINING))
            out.add(StationButton.action(chore.id(), "He is " + chore.id(), "after", player -> HubClaude.visit(player, chore, true)));
        out.add(StationButton.action("mending", "He is mending", "before", player -> HubClaude.visit(player, Chore.MENDING, false)));
        out.add(StationButton.action("bell", "Ring for him", "at the gate", player -> HubClaude.visit(player, Chore.SORTING, true)));
        out.add(StationButton.action("won", "Back from a run", "won", player -> back(player, Run.Outcome.WON, true)));
        out.add(StationButton.action("lost", "Back from a run", "lost", player -> back(player, Run.Outcome.WIPED, false)));
        return out;
    }

    private static void back(net.minecraft.server.level.ServerPlayer player, Run.Outcome how, boolean after) {
        HubClaude.pretend(how);
        com.killclaude.world.hub.Hub.toLand(player, after);
    }
}
