package com.killclaude.rooms.content.frontier.hidden.last_call;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.stations.WorldStation;
import com.killclaude.rooms.content.frontier.FrontierLayer;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** Last Call's stockroom without the fights before it, and The Player Piano from each of its rounds. */
@PlaygroundStation
public final class LastCallStation extends BasicStation {
    public LastCallStation() {
        super("last_call_rooms", "LAST CALL", District.WORLDS, WorldStation.order(FrontierLayer.LAYER) + 2, Blocks.BROWN_WOOL);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("stock", "The stockroom", "kegs on brass plates", player -> start(player, 0, true)),
                StationButton.action("wave_1", "Player Piano: round 1", "two tunes, a keg", player -> start(player, 1, false)),
                StationButton.action("wave_2", "Player Piano: round 2", "two rolls, two kegs", player -> start(player, 2, false)),
                StationButton.action("wave_3", "Player Piano: round 3", "the shutter, the plates", player -> start(player, 3, false)));
    }

    /** What a button does: a practice run in the stockroom, or with the piano in this round. The robot calls it too. */
    public static void start(ServerPlayer player, int wave, boolean stock) {
        LastCall.practise(wave, stock);
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "killclaude run boss " + LastCall.ID);
    }
}
