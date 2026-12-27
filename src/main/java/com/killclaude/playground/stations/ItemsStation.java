package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** What the items module adds (docs/m2b/items.md), by the handful. */
@PlaygroundStation
public final class ItemsStation extends BasicStation {
    public ItemsStation() {
        super("items", "ITEMS", District.LOOT, 10, Blocks.PINK_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.asPlayer("passives", "Passives", "one of each", "killclaude playground items passives"),
                StationButton.asPlayer("accessories", "Accessories", "one of each", "killclaude playground items accessories"),
                StationButton.asPlayer("many", "10 of each", "every passive", "killclaude playground items many"),
                StationButton.asPlayer("healing", "Healing", "Hotfix + Patch", "killclaude playground items healing"),
                StationButton.asPlayer("container", "Heart", "container", "killclaude playground items container"),
                StationButton.asPlayer("pieces", "Heart Pieces", "x4", "killclaude playground items pieces"),
                StationButton.asPlayer("tokens", "Tokens", "+25", "killclaude playground items tokens"),
                StationButton.asPlayer("sorted", "Mixed kit", "who goes where", "killclaude playground items sorted"),
                StationButton.asPlayer("full", "Full pack", "and one more", "killclaude playground items full"),
                StationButton.asPlayer("reset", "Reset", "items + purse", "killclaude playground items reset"));
    }
}
