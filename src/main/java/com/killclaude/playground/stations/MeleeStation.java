package com.killclaude.playground.stations;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Blades, discs, grenades and summons. Blades, discs and summons come from {@link WeaponLoot}: a new one that can drop is here without a line of code. */
@PlaygroundStation
public final class MeleeStation extends BasicStation {
    public MeleeStation() {
        super("melee", "BLADES + THROWN", District.WEAPONS, 40, Blocks.RED_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>(WeaponLoot.all().stream().filter(e -> KINDS.contains(e.kind())).map(e -> StationButton.action(e.id(), e.stack().get().getHoverName().getString(),
                e.tier().name().toLowerCase(Locale.ROOT), player -> Hands.give(player, e.stack().get())).with(e.stack())).toList());
        // A grenade is a supply: it has no tier.
        out.add(StationButton.action("hard_reset", new ItemStack(ThrownModule.HARD_RESET.get()).getHoverName().getString(), "four",
                player -> Hands.give(player, new ItemStack(ThrownModule.HARD_RESET.get(), 4))));
        out.add(StationButton.action("rate_limiter", new ItemStack(ThrownModule.RATE_LIMITER.get()).getHoverName().getString(), "four",
                player -> Hands.give(player, new ItemStack(ThrownModule.RATE_LIMITER.get(), 4))));
        return out;
    }

    private static final Set<WeaponLoot.Kind> KINDS = Set.of(WeaponLoot.Kind.MELEE_THROWN, WeaponLoot.Kind.SUMMON);
}
