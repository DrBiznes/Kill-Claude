package com.killclaude.playground.stations;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.spell.SpellModule;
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

/** Every wand and book, and the scroll. Wands and books come from {@link WeaponLoot}: a new one that can drop is here without a line of code. */
@PlaygroundStation
public final class MagicStation extends BasicStation {
    public MagicStation() {
        super("magic", "MAGIC", District.WEAPONS, 20, Blocks.BLUE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>(WeaponLoot.all().stream().filter(e -> KINDS.contains(e.kind())).map(e -> StationButton.action(e.id(), e.stack().get().getHoverName().getString(),
                e.tier().name().toLowerCase(Locale.ROOT), player -> Hands.give(player, e.stack().get())).with(e.stack())).toList());
        // A scroll is a supply: it has no tier.
        out.add(StationButton.action("scroll_of_interrupt", new ItemStack(SpellModule.SCROLL_OF_INTERRUPT.get()).getHoverName().getString(), "four",
                player -> Hands.give(player, new ItemStack(SpellModule.SCROLL_OF_INTERRUPT.get(), 4))));
        return out;
    }

    private static final Set<WeaponLoot.Kind> KINDS = Set.of(WeaponLoot.Kind.WAND, WeaponLoot.Kind.BOOK);
}
