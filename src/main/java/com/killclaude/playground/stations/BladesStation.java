package com.killclaude.playground.stations;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.Tier;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.block.Block;

/**
 * The blades, discs and summons of one tier of {@link WeaponLoot}, a button each: a new one that can drop is here without a line of code.
 * Grenades are with the supplies ({@link RegistryStations}).
 */
abstract class BladesStation extends BasicStation {
    private final Tier tier;

    BladesStation(String id, String title, int order, Block colour, Tier tier) {
        super(id, title, District.WEAPONS, order, colour);
        this.tier = tier;
    }

    @Override
    public List<StationButton> buttons() {
        return WeaponLoot.all().stream().filter(e -> KINDS.contains(e.kind()) && e.tier() == tier).map(e -> StationButton.action(e.id(),
                e.stack().get().getHoverName().getString(), e.stack().get().getItem() instanceof com.killclaude.combat.melee.MeleeItem ? "with RMB skill" : "in your hand",
                player -> Hands.give(player, e.stack().get())).with(e.stack())).toList();
    }

    private static final Set<WeaponLoot.Kind> KINDS = Set.of(WeaponLoot.Kind.MELEE_THROWN, WeaponLoot.Kind.SUMMON);
}
