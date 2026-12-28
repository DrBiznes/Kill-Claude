package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.PlayerSwitches;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** You: health, game mode, inventory, and the playground itself. */
@PlaygroundStation
public final class PlayerStation extends BasicStation {
    public PlayerStation() {
        super("player", "PLAYER", District.PLAZA, 40, Blocks.GREEN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("heal", "Heal", "+ food", "killclaude arena heal"),
                StationButton.toggle("safe", "Can't be hurt", () -> PlayerSwitches.isSafe() ? "on" : "off", PlayerSwitches::toggleSafe),
                StationButton.command("clear_inv", "Clear", "inventory", "clear @p"),
                StationButton.command("build", "Creative", "fly, build, unseen", "gamemode creative @p"),
                StationButton.command("fight", "Fight mode", "as in a run", "gamemode adventure @p"),
                StationButton.command("ghost", "Spectator", "through walls", "gamemode spectator @p"),
                StationButton.command("rebuild", "Rebuild", "playground", "killclaude playground rebuild"));
    }
}
