package com.killclaude.items;

import com.killclaude.combat.Move;
import com.killclaude.director.LootRolls;
import com.killclaude.director.LootRolls.Entry;
import com.killclaude.director.LootRolls.Kind;
import com.killclaude.director.LootRolls.Source;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What this module puts in the loot tables (docs/TIERS.md §3). */
final class ItemLoot {
    private ItemLoot() {}

    /** Within a tier, all jewellery together drops this many times as often as armour. */
    private static final double JEWELLERY = 3;

    static void register() {
        for (Passive passive : Passive.values()) {
            // Armour's four pieces share one weight, so the jewellery of a tier shares three.
            double weight = !passive.accessory ? 1
                    : JEWELLERY / Arrays.stream(Passive.values()).filter(p -> p.accessory && p.tier == passive.tier).count();
            tiered(passive.id, passive.accessory ? Kind.ACCESSORY : Kind.ITEM, passive.tier, weight,
                    () -> ItemModule.item(passive), passive::useful, passive.tags);
        }
        // Once more for the big chest, which always has a move to offer. No tier: any of the three will do.
        for (Move move : Move.values()) {
            LootRolls.register(new Entry("move/" + move.id(), Kind.MOVE, 1, 3, 1, EnumSet.of(Source.BIG_CHEST), (player, random) -> new ItemStack(ItemModule.item(Passive.of(move))),
                    false, null, player -> player.getInventory().countItem(ItemModule.item(Passive.of(move))) == 0, java.util.Set.of()));
        }
        // Vanilla armour is damage reduction in a run (COMBAT §2.9), so it shares the defensive pool.
        armour(Tier.COMMON, "chainmail", Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS);
        armour(Tier.UNCOMMON, "iron", Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);

        // Chests can make the Hotfix better for good. Enemies, supply crates and deliveries only fill it up.
        EnumSet<Source> chests = EnumSet.of(Source.HIDDEN_CHEST, Source.BIG_CHEST, Source.SMALL_CHEST, Source.LARGE_CHEST, Source.GOLDEN_CHEST,
                Source.WEAPON_CHEST, Source.MEDICAL_CHEST);
        healing("item/update", 4, chests, () -> new ItemStack(ItemModule.UPDATE.get()), player -> Hotfix.version(player) < ItemTuning.HOTFIX_VERSIONS);
        healing("item/patches", 6, chests, () -> new ItemStack(ItemModule.PATCH.get(), 3), player -> true);
        healing("item/patch", 1, EnumSet.complementOf(chests), () -> new ItemStack(ItemModule.PATCH.get(), 2), player -> true);

        // Exploring finds pieces; only the exam, which stands in for the Guardian, gives a whole container.
        heart("item/heart_piece", EnumSet.complementOf(EnumSet.of(Source.EXAM)), ItemModule.HEART_PIECE::get);
        heart("item/heart_container", EnumSet.of(Source.EXAM), ItemModule.HEART_CONTAINER::get);
    }

    private static void armour(Tier tier, String set, Item... pieces) {
        for (int i = 0; i < pieces.length; i++) {
            Item piece = pieces[i];
            tiered(set + "_" + i, Kind.ACCESSORY, tier, 1.0 / pieces.length, () -> piece, player -> true, BuildTag.of(BuildTag.TANKY));
        }
    }

    private static void tiered(String id, Kind kind, Tier tier, double weight, Supplier<Item> item, Predicate<ServerPlayer> useful, Set<BuildTag> tags) {
        LootRolls.register(new Entry("item/" + id, kind, 1, 3, weight, EnumSet.allOf(Source.class),
                (player, random) -> new ItemStack(item.get()), false, tier, useful, tags));
    }

    private static void healing(String id, double weight, EnumSet<Source> sources, Supplier<ItemStack> make, Predicate<ServerPlayer> useful) {
        LootRolls.register(new Entry(id, Kind.HEALING, 1, 3, weight, sources, (player, random) -> make.get(), false, null, useful, Set.of()));
    }

    private static void heart(String id, EnumSet<Source> sources, Supplier<? extends Item> item) {
        LootRolls.register(new Entry(id, Kind.HEART, 1, 3, 1, sources, (player, random) -> new ItemStack(item.get()), false));
    }
}
