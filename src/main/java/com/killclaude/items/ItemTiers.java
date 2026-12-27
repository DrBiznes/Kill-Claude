package com.killclaude.items;

import com.killclaude.combat.loot.WeaponLoot;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import org.jetbrains.annotations.Nullable;

/** Which items have a tier (docs/TIERS.md §2, §6). */
public final class ItemTiers {
    private ItemTiers() {}

    /** The tier of a stack, or null for things without one: supplies, healing, hearts, tools, food. */
    public static @Nullable Tier of(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Tier tier = byRarity(stack.getRarity());
        if (tier != Tier.COMMON) return tier;
        // White is also the colour of everything without a tier.
        return stack.getItem() instanceof PassiveItem || stack.getItem() instanceof ArmorItem || WeaponLoot.isWeapon(stack) ? tier : null;
    }

    /** The tier a name colour stands for. */
    public static @Nullable Tier byRarity(Rarity rarity) {
        for (Tier tier : Tier.values()) if (tier.rarity() == rarity) return tier;
        return null;
    }

    /** Minecraft's own items that drop in a run. */
    static void vanilla(ModifyDefaultComponentsEvent event) {
        for (Item item : new Item[] {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS}) {
            event.modify(item, components -> components.set(DataComponents.RARITY, Tier.UNCOMMON.rarity()));
        }
        event.modify(Items.GOLDEN_APPLE, components -> components.set(DataComponents.RARITY, Rarity.COMMON));
    }
}
