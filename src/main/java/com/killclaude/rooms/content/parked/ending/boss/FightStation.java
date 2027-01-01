package com.killclaude.rooms.content.parked.ending.boss;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The last fight as practice, from any of its parts. */
@PlaygroundStation
public final class FightStation extends BasicStation {
    public FightStation() {
        super("last_fight", "THE LAST FIGHT", District.ENDING, 20, Blocks.ORANGE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("table", "The whole fight", "starts a run", player -> start(player, 0)),
                StationButton.action("mecha", "From the mech", "starts a run", player -> start(player, 1)),
                StationButton.action("tower", "From the tower", "starts a run", player -> start(player, 2)),
                StationButton.action("blow", "The last blow", "starts a run", player -> start(player, 3)));
    }

    private static void start(ServerPlayer player, int part) {
        Waiting.from = part;
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(2), "killclaude run ending " + LastTown.ID);
    }
}
