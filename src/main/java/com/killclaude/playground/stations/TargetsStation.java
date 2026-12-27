package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.PlayerSwitches;
import com.killclaude.playground.lab.TargetRange;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Targets on the range that show what they took ({@link TargetRange}), and ammunition. */
@PlaygroundStation
public final class TargetsStation extends BasicStation {
    public TargetsStation() {
        super("targets", "TARGETS", District.WEAPONS, 50, Blocks.ORANGE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("row", "Row", "5 to 40 blocks", player -> TargetRange.set(player, TargetRange.Setup.ROW)),
                StationButton.action("crowd", "Crowd", "9 at 10 blocks", player -> TargetRange.set(player, TargetRange.Setup.CROWD)),
                StationButton.action("moving", "Moving", "3 speeds", player -> TargetRange.set(player, TargetRange.Setup.MOVING)),
                StationButton.toggle("kind", "Target is a", TargetRange::typeName, TargetRange::nextType),
                StationButton.toggle("ammo", "Endless ammo", () -> PlayerSwitches.isEndlessAmmo() ? "on" : "off", PlayerSwitches::toggleEndlessAmmo),
                StationButton.asPlayer("refill", "Refill", "ammo + charges", "killclaude arena give refill"),
                StationButton.asPlayer("benched", "Old guns", "benched builds", "killclaude arena give benched"),
                StationButton.action("remove", "Remove", "targets", player -> TargetRange.clear(player.serverLevel())));
    }
}
