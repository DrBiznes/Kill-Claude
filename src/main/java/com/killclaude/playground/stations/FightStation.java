package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.EnemyLab;
import com.killclaude.playground.lab.PlayerSwitches;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** How the enemy buttons spawn, and the four preset waves. */
@PlaygroundStation
public final class FightStation extends BasicStation {
    public FightStation() {
        super("fight", "FIGHT", District.ENEMIES, 20, Blocks.BROWN_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.toggle("group", "How many", EnemyLab::groupLabel, EnemyLab::nextGroup),
                StationButton.toggle("elite", "Elite", () -> EnemyLab.isElite() ? "on" : "off", EnemyLab::toggleElite),
                StationButton.toggle("freeze", "Freeze", () -> EnemyLab.isFrozen() ? "on" : "off", EnemyLab::toggleFrozen),
                StationButton.toggle("safe", "Can't be hurt", () -> PlayerSwitches.isSafe() ? "on" : "off", PlayerSwitches::toggleSafe),
                StationButton.command("clear", "Clear", "all enemies", "killclaude arena clear"),
                StationButton.action("wave1", "Wave 1", "6 Tokens", player -> EnemyLab.wave(player, 1)),
                StationButton.action("wave2", "Wave 2", "Cursors+Tokens", player -> EnemyLab.wave(player, 2)),
                StationButton.action("wave3", "Wave 3", "Spinner+Tokens", player -> EnemyLab.wave(player, 3)),
                StationButton.action("wave4", "Wave 4", "everything", player -> EnemyLab.wave(player, 4)));
    }
}
