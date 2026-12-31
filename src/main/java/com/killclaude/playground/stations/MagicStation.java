package com.killclaude.playground.stations;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.spell.Spell;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Wands;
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

/** Every wand, staff and tome of {@link WeaponLoot}: a new one that can drop is here without a line of code. Scrolls are with the supplies ({@link RegistryStations}). */
@PlaygroundStation
public final class MagicStation extends BasicStation {
    public MagicStation() {
        super("magic", "MAGIC", District.WEAPONS, 20, Blocks.BLUE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> buttons = new ArrayList<>();
        // One of each style on the hotbar, to go from one to the next.
        buttons.add(StationButton.action("three_styles", "All three styles", "wand, staff, tome", player -> {
            for (Spell spell : List.of(Tomes.BOOK_OF_FULL_ATTENTION.get().spell(), Staffs.EMBER_WAND.get().spell(), Wands.SPARK_WAND.get().spell())) {
                Hands.give(player, new ItemStack(SpellModule.item(spell)));
            }
        }).with(() -> new ItemStack(Staffs.EMBER_WAND.get())));
        WeaponLoot.all().stream().filter(e -> KINDS.contains(e.kind())).map(e -> StationButton.action(e.id(), e.stack().get().getHoverName().getString(),
                e.tier().name().toLowerCase(Locale.ROOT), player -> Hands.give(player, e.stack().get())).with(e.stack())).forEach(buttons::add);
        return buttons;
    }

    private static final Set<WeaponLoot.Kind> KINDS = Set.of(WeaponLoot.Kind.MAGIC);
}
