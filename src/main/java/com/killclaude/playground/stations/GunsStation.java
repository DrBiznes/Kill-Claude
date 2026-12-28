package com.killclaude.playground.stations;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.Tier;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.level.block.Blocks;

/** The Common and Uncommon guns, one button each; {@link RareGunsStation} has the rest. Fills itself from {@link WeaponLoot}: a new one that can drop is here without a line of code. */
@PlaygroundStation
public final class GunsStation extends BasicStation {
    public GunsStation() {
        super("guns", "GUNS", District.WEAPONS, 10, Blocks.YELLOW_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return guns(Set.of(Tier.COMMON, Tier.UNCOMMON));
    }

    static List<StationButton> guns(Set<Tier> tiers) {
        return WeaponLoot.all().stream().filter(e -> e.kind() == WeaponLoot.Kind.GUN && tiers.contains(e.tier())).map(e -> StationButton.action(e.id(), e.stack().get().getHoverName().getString(),
                e.tier().name().toLowerCase(Locale.ROOT), player -> Hands.give(player, e.stack().get())).with(e.stack())).toList();
    }
}
