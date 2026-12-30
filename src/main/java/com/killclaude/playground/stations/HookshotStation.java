package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Yards;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The Hookshot and its range: three anchors over a gap, and a tower. */
@PlaygroundStation
public final class HookshotStation extends BasicStation {
    public HookshotStation() {
        super("hookshot", "HOOKSHOT", District.HOOKSHOT, 10, Blocks.ORANGE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("take", "Hookshot", "take it", "killclaude playground items hookshot"),
                StationButton.action("stub", "Stub", "hook its handle", player -> com.killclaude.playground.lab.EnemyLab.spawn(player, com.killclaude.enemy.EnemyEntities.STUB.id())),
                StationButton.action("start", "Start pad", "go there",
                        player -> PlaygroundBuilder.put(player, Vec3.atBottomCenterOf(Yards.HOOK_START), 0)));
    }
}
