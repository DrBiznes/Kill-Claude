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
                StationButton.asPlayer("common", "Common", "one of each", "killclaude playground items common"),
                StationButton.asPlayer("uncommon", "Uncommon", "one of each", "killclaude playground items uncommon"),
                StationButton.asPlayer("rare", "Rare", "one of each", "killclaude playground items rare"),
                StationButton.asPlayer("legendary", "Legendary", "one of each", "killclaude playground items legendary"),
                StationButton.asPlayer("many", "10 of each", "every passive", "killclaude playground items many"),
                StationButton.asPlayer("healing", "Hotfix", "a new one", "killclaude playground items healing"),
                StationButton.asPlayer("patch", "Patch", "one charge", "killclaude playground items patch"),
                StationButton.asPlayer("update", "Update", "next version", "killclaude playground items update"),
                StationButton.asPlayer("better_healing", "Healing", "its 3 passives", "killclaude playground items better_healing"),
                StationButton.asPlayer("defence", "Defence", "the 6 new ones", "killclaude playground items defence"),
                StationButton.asPlayer("procs", "Procs", "the 9 new ones", "killclaude playground items procs"),
                StationButton.asPlayer("luck", "Lucky Seed", "press for more", "killclaude playground items luck"),
                StationButton.asPlayer("hurt", "Hurt me", "to one heart", "killclaude playground items hurt"),
                StationButton.asPlayer("container", "Heart", "container", "killclaude playground items container"),
                StationButton.asPlayer("pieces", "Heart Pieces", "x4", "killclaude playground items pieces"),
                StationButton.asPlayer("tokens", "Tokens", "+25", "killclaude playground items tokens"),
                StationButton.asPlayer("sorted", "Mixed kit", "who goes where", "killclaude playground items sorted"),
                StationButton.asPlayer("full", "Full pack", "and one more", "killclaude playground items full"),
                StationButton.asPlayer("reset", "Reset", "items + purse", "killclaude playground items reset"));
    }
}
