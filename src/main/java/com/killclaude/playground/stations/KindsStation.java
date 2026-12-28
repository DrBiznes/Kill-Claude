package com.killclaude.playground.stations;

import com.killclaude.items.BuildTag;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** For every {@link BuildTag} one of each item that suits it. Fills itself from the items' own tags. */
@PlaygroundStation
public final class KindsStation extends BasicStation {
    public KindsStation() {
        super("kinds", "ITEMS BY KIND", District.LOOT, 7, Blocks.PURPLE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return Arrays.stream(BuildTag.values()).filter(tag -> !with(tag).isEmpty()).map(tag -> {
            String id = tag.name().toLowerCase(Locale.ROOT);
            return StationButton.action(id, StationButton.words(id), with(tag).size() + " items", player -> Hands.giveAll(player, with(tag).stream().map(p -> new ItemStack(ItemModule.item(p))).toList()))
                    .with(() -> new ItemStack(ItemModule.item(with(tag).getFirst())));
        }).toList();
    }

    private static List<Passive> with(BuildTag tag) {
        return Arrays.stream(Passive.values()).filter(passive -> passive.tags.contains(tag)).toList();
    }
}
