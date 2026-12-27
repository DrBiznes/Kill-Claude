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
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Every wand, book and scroll. Wands and books come from {@link WeaponLoot}: a new one that can drop is here without a line of code. */
@PlaygroundStation
public final class MagicStation extends BasicStation {
    public MagicStation() {
        super("magic", "MAGIC", District.WEAPONS, 20, Blocks.BLUE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>(WeaponLoot.all().stream().filter(e -> KINDS.contains(e.kind())).map(e -> StationButton.action(e.id(), e.stack().get().getHoverName().getString(),
                e.tier().name().toLowerCase(Locale.ROOT), player -> Hands.give(player, e.stack().get()))).toList());
        // Scrolls are supplies: they have no tier.
        for (Supplier<? extends Item> scroll : List.<Supplier<? extends Item>>of(SpellModule.SCROLL_OF_PULSE, SpellModule.SCROLL_OF_INTERRUPT, SpellModule.SCROLL_OF_BLINK)) {
            out.add(StationButton.action(BuiltInRegistries.ITEM.getKey(scroll.get()).getPath(), new ItemStack(scroll.get()).getHoverName().getString(), "four",
                    player -> Hands.give(player, new ItemStack(scroll.get(), 4))));
        }
        return out;
    }

    private static final Set<WeaponLoot.Kind> KINDS = Set.of(WeaponLoot.Kind.WAND, WeaponLoot.Kind.BOOK);
}
