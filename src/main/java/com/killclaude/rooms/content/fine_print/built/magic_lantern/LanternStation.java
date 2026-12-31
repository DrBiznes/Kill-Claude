package com.killclaude.rooms.content.fine_print.built.magic_lantern;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;

/** The Magic Lantern from any of its stages, each seen from the side (docs/layers/fine_print/MAGIC_LANTERN.md). */
@PlaygroundStation
public final class LanternStation extends BasicStation {
    public LanternStation() {
        super("magic_lantern_stages", "MAGIC LANTERN", District.PLOTS, 13, Blocks.BLACK_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("door", "From its door", "the whole branch", "killclaude run branch " + MagicLantern.ID),
                stage("hill", "1 The hill", "ride the shadow up"),
                stage("boxing", "2 Shadow boxing", "a fight on shadows"),
                stage("tower", "3 Wall and tower", "two cards"),
                stage("box", "4 The prompter's box", "your own eyes again"),
                stage("chimney", "5 House and chimney", "your lift is in the way"),
                StationButton.command("boss", "6 Tall Tale", "the boss", "killclaude run boss " + MagicLantern.ID));
    }

    private static StationButton stage(String id, String label, String sub) {
        return StationButton.action(id, label, sub, player -> start(player, id));
    }

    /** Starts the branch as its own button does, and says which stage the party is put on once the level is there. */
    private static void start(ServerPlayer player, String stage) {
        MagicLantern.startAt = stage;
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "killclaude run branch " + MagicLantern.ID);
    }
}
