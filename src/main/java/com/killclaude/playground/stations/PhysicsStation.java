package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.Yards;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Loose Sable bodies and Tool Use, in the yard to the west. */
@PlaygroundStation
public final class PhysicsStation extends BasicStation {
    public PhysicsStation() {
        super("physics", "PHYSICS", District.PHYSICS, 10, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("tool_use", "Tool Use", "grab + throw", "killclaude playground tool"),
                StationButton.command("targets", "Targets", "3 Tokens", "killclaude playground targets"),
                StationButton.action("stub", "Stub", "pull it out", player -> com.killclaude.playground.lab.EnemyLab.spawn(player, com.killclaude.enemy.EnemyEntities.STUB.id())),
                StationButton.command("crate", "Crate", "", "killclaude playground prop crate"),
                StationButton.command("weight", "Iron block", "heavy?", "killclaude playground prop weight"),
                StationButton.command("big_crate", "Big crate", "2x2x2", "killclaude playground prop big_crate"),
                StationButton.command("stack", "Stack", "3 crates", "killclaude playground prop stack"),
                StationButton.command("beam", "Beam", "5 long", "killclaude playground prop beam"),
                StationButton.command("wall", "Brick wall", "12 bodies", "killclaude playground prop wall"),
                StationButton.command("seesaw", "Seesaw", "hinged", "killclaude playground prop seesaw"),
                StationButton.command("jenga", "Jenga", "Sable's own", "execute positioned " + Yards.JENGA_SPOT.getX() + " " + Yards.JENGA_SPOT.getY() + " "
                        + Yards.JENGA_SPOT.getZ() + " run sable spawn jenga 6"),
                StationButton.command("kick", "Kick", "launch all", "killclaude playground kick"),
                StationButton.command("clear_bodies", "Clear", "all bodies", "killclaude playground clear"));
    }
}
