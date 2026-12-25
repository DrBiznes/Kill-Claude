package com.killclaude.items;

import com.killclaude.director.LootRolls;
import com.killclaude.director.LootRolls.Entry;
import com.killclaude.director.LootRolls.Kind;
import com.killclaude.director.LootRolls.Source;
import java.util.EnumSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

/** What this module puts in the loot tables (FIRST_PLAYABLE §5). Weights are first guesses. */
final class ItemLoot {
    private ItemLoot() {}

    /** Weight at loot tiers 1, 2 and 3: commons thin out and rares come in. */
    private static double[] weights(Rarity rarity) {
        return switch (rarity) {
            case COMMON -> new double[] {6, 4, 2};
            case UNCOMMON -> new double[] {2, 4, 4};
            default -> new double[] {0.4, 1.5, 4};
        };
    }

    static void register() {
        for (Passive passive : Passive.values()) {
            Kind kind = passive.accessory ? Kind.ACCESSORY : Kind.ITEM;
            double[] weights = weights(passive.rarity);
            for (int tier = 1; tier <= 3; tier++) {
                LootRolls.register("item/" + passive.id + "/" + tier, kind, tier, tier, weights[tier - 1],
                        () -> new ItemStack(ItemModule.item(passive)));
            }
        }
        // Vanilla armour is damage reduction in a run (COMBAT §2.9), so it shares the defensive pool.
        armour("chainmail_helmet", Items.CHAINMAIL_HELMET, 1, 2);
        armour("chainmail_chestplate", Items.CHAINMAIL_CHESTPLATE, 1, 2);
        armour("chainmail_leggings", Items.CHAINMAIL_LEGGINGS, 1, 2);
        armour("chainmail_boots", Items.CHAINMAIL_BOOTS, 1, 2);
        armour("iron_helmet", Items.IRON_HELMET, 2, 3);
        armour("iron_chestplate", Items.IRON_CHESTPLATE, 2, 3);
        armour("iron_leggings", Items.IRON_LEGGINGS, 2, 3);
        armour("iron_boots", Items.IRON_BOOTS, 2, 3);

        LootRolls.register("item/hotfix", Kind.HEALING, 1, 3, 4, () -> new ItemStack(ItemModule.HOTFIX.get(), 2));
        LootRolls.register("item/patch", Kind.HEALING, 1, 3, 3, () -> new ItemStack(ItemModule.PATCH.get()));
        LootRolls.register("item/golden_apple", Kind.HEALING, 2, 3, 0.7, () -> new ItemStack(Items.GOLDEN_APPLE));

        // Exploring finds pieces; only the exam, which stands in for the Guardian, gives a whole container.
        heart("item/heart_piece", EnumSet.complementOf(EnumSet.of(Source.EXAM)), ItemModule.HEART_PIECE::get);
        heart("item/heart_container", EnumSet.of(Source.EXAM), ItemModule.HEART_CONTAINER::get);
    }

    private static void armour(String id, Item item, int minTier, int maxTier) {
        LootRolls.register("item/" + id, Kind.ACCESSORY, minTier, maxTier, 1, () -> new ItemStack(item));
    }

    private static void heart(String id, EnumSet<Source> sources, java.util.function.Supplier<? extends Item> item) {
        LootRolls.register(new Entry(id, Kind.HEART, 1, 3, 1, sources, (player, random) -> new ItemStack(item.get()), false));
    }
}
