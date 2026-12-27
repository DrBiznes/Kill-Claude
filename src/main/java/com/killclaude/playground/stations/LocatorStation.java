package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Test marks for the locator bar. */
@PlaygroundStation
public final class LocatorStation extends BasicStation {
    public LocatorStation() {
        super("locator", "LOCATOR", District.ROOMS, 20, Blocks.LIGHT_BLUE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("teammates", "Teammates", "2 stand-ins", "killclaude playground locator teammates"),
                StationButton.command("downed", "Down A", "on / off", "killclaude playground locator downed"),
                StationButton.command("guardian", "Guardian", "arena far side", "killclaude playground locator guardian"),
                StationButton.command("chest", "Big chest", "platform yard", "killclaude playground locator chest"),
                StationButton.command("exit", "Exit", "high up", "killclaude playground locator exit"),
                StationButton.command("clear", "Clear", "all markers", "killclaude playground locator clear"));
    }
}
