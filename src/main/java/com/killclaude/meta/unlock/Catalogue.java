package com.killclaude.meta.unlock;

import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Every item there is to collect, made from the lists that chests roll from, so a new weapon or passive is in it by itself. Not in it:
 * what has no tier, such as healing and grenades, and Minecraft's armour. The same on both sides.
 */
public final class Catalogue {
    private Catalogue() {}

    /** One for each wall of the storage hall. RARE_ITEMS holds the Legendaries, too. */
    public enum Section { WEAPONS, ITEMS, RARE_ITEMS }

    public record Shown(String id, Section section, Tier tier, Supplier<ItemStack> stack) {
        public Component name() {
            return stack.get().getHoverName().copy().withColor(tier.color);
        }
    }

    private static @Nullable List<Shown> all;

    /** Common first within each section. Built on first use, after registration. */
    public static synchronized List<Shown> all() {
        if (all != null) return all;
        List<Shown> out = new ArrayList<>();
        for (WeaponLoot.Entry entry : WeaponLoot.all()) out.add(new Shown(entry.id(), Section.WEAPONS, entry.tier(), entry.stack()));
        for (Passive passive : Passive.values()) {
            out.add(new Shown(passive.id, passive.tier.compareTo(Tier.RARE) < 0 ? Section.ITEMS : Section.RARE_ITEMS, passive.tier, () -> new ItemStack(ItemModule.item(passive))));
        }
        out.sort(Comparator.comparing(Shown::section).thenComparing(Shown::tier));
        all = List.copyOf(out);
        return all;
    }

    public static List<Shown> of(Section section) {
        return all().stream().filter(shown -> shown.section() == section).toList();
    }

    public static @Nullable Shown byId(String id) {
        return all().stream().filter(shown -> shown.id().equals(id)).findFirst().orElse(null);
    }

    /** How many of all items somebody has. */
    public static int count(Unlocked mine) {
        return (int) all().stream().filter(shown -> mine.has(shown.id())).count();
    }
}
