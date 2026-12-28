package com.killclaude.playground.stations;

import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.IntroLab;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Every boss's film (docs/CAMERA.md §4a), without the run that leads to it: the boss comes in where you look. Fills itself. */
@PlaygroundStation
public final class IntrosStation extends BasicStation {
    public IntrosStation() {
        super("intros", "BOSS INTROS", District.WORLDS, 6, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return EnemyEntities.all().stream().filter(Enemy::isBoss).map(boss -> StationButton.action(boss.id().getPath(), BranchBoards.boss(boss.id()), "comes in where you look",
                player -> IntroLab.show(player, boss.id()))).toList();
    }
}
