package com.killclaude.rooms.content.fine_print;

import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * The Fine Print's branches, while the layer is not in a run: each from its door and at its boss. They are lent a door by another
 * world's map ({@link Wings#guests}), so the sky and the way there are not theirs yet.
 */
@PlaygroundStation
public final class FinePrintStation extends BasicStation {
    public static final String WORLD = "fine_print";

    public FinePrintStation() {
        super("fine_print_branches", "FINE PRINT BRANCHES", District.WORLDS, 10 + 10 * Layers.ALL.size() + 1, PaperBlocks.SCALES.get());
    }

    @Override
    public int columns() {
        return 2;
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Wings.Guest guest : Wings.guests()) {
            if (!WORLD.equals(guest.world())) continue;
            Wings.Wing wing = guest.wing();
            out.add(StationButton.command(wing.id(), wing.title().getString(), "from its door", "killclaude run branch " + wing.id()));
            out.add(StationButton.command(wing.id() + "_boss", wing.boss() == null ? "Its last fight" : BuiltInRegistries.ENTITY_TYPE.get(wing.boss()).getDescription().getString(), "the boss",
                    "killclaude run boss " + wing.id()));
        }
        return out;
    }
}
