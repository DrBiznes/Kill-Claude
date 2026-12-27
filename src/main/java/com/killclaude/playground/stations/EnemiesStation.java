package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.EnemyLab;
import com.killclaude.playground.lab.EnemyTypes;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Every enemy, weakest first. Fills itself: an enemy that is registered is here without a line of code. */
@PlaygroundStation
public final class EnemiesStation extends BasicStation {
    public EnemiesStation() {
        super("enemies", "ENEMIES", District.ENEMIES, 10, Blocks.RED_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return EnemyTypes.common().stream().map(e -> StationButton.action(e.path(), e.name(), Math.round(e.health()) + " health",
                player -> EnemyLab.spawn(player, e.id()))).toList();
    }
}
