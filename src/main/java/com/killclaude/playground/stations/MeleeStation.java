package com.killclaude.playground.stations;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.level.block.Blocks;

/** Blades, discs and summons of {@link WeaponLoot}: a new one that can drop is here without a line of code. Grenades are with the supplies ({@link RegistryStations}). */
@PlaygroundStation
public final class MeleeStation extends BasicStation {
    public MeleeStation() {
        super("melee", "BLADES + THROWN", District.WEAPONS, 40, Blocks.RED_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return WeaponLoot.all().stream().filter(e -> KINDS.contains(e.kind())).map(e -> StationButton.action(e.id(), e.stack().get().getHoverName().getString(),
                e.tier().name().toLowerCase(Locale.ROOT), player -> Hands.give(player, e.stack().get())).with(e.stack())).toList();
    }

    private static final Set<WeaponLoot.Kind> KINDS = Set.of(WeaponLoot.Kind.MELEE_THROWN, WeaponLoot.Kind.SUMMON);
}
