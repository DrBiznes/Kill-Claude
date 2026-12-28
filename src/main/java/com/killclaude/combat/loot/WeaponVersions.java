package com.killclaude.combat.loot;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.reply.ReplyAll;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A weapon's version (docs/COMBAT_AND_ITEMS.md §2.2a): one found on the second layer is v2, and each version hits harder. The first
 * has no mark at all. The {@link WeaponShrine} brings an old one up to date.
 */
public final class WeaponVersions {
    private WeaponVersions() {}

    private static final String NAME = "killclaude.weapon.version";

    public static int of(ItemStack stack) {
        return stack.getOrDefault(WeaponLootModule.VERSION.get(), 1);
    }

    /** What a version's damage is multiplied by. */
    public static double power(int version) {
        return 1 + LootTuning.VERSION_DAMAGE * (version - 1);
    }

    /** The version of what is found on a layer. */
    public static int ofLayer(int layer) {
        return Math.clamp(layer, 1, LootTuning.VERSIONS);
    }

    /** Gives a weapon this version, and says so in its name. */
    public static ItemStack set(ItemStack stack, int version) {
        Component plain = plainName(stack);
        if (version <= 1) {
            stack.remove(WeaponLootModule.VERSION.get());
            stack.set(DataComponents.ITEM_NAME, plain);
        } else {
            stack.set(WeaponLootModule.VERSION.get(), version);
            stack.set(DataComponents.ITEM_NAME, Component.translatable(NAME, plain, version));
        }
        return stack;
    }

    /** Something just found: a weapon gets the version of the layer the run is in, anything else stays as it is. */
    public static ItemStack found(ItemStack stack) {
        int version = ofLayer(WeaponShrine.layer());
        return version > 1 && WeaponLoot.isWeapon(stack) ? set(stack, version) : stack;
    }

    /** Its name without the version. */
    public static Component plainName(ItemStack stack) {
        Component name = stack.get(DataComponents.ITEM_NAME);
        if (name == null) return stack.getItem().getName(stack);
        return name.getContents() instanceof TranslatableContents words && words.getKey().equals(NAME) && words.getArgs()[0] instanceof Component plain ? plain : name;
    }

    /** What the weapon behind a hit multiplies its damage by. A spell or a letter lands after the hand has moved on, so then it is the best one carried. */
    public static double power(DamageEvent event) {
        if (event.weapon != null) return power(of(event.weapon));
        if (!(event.attacker instanceof Player player)) return 1;
        Item item = behind(event.sourceId);
        if (item == null) return 1;
        if (player.getMainHandItem().is(item)) return power(of(player.getMainHandItem()));
        int best = 1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) best = Math.max(best, of(stack));
        }
        return power(best);
    }

    private static @Nullable Item behind(ResourceLocation source) {
        ResourceLocation id = source.equals(KcIds.ATK_BLADE_COMBO) || source.equals(KcIds.ATK_BLADE_RISING) ? KcIds.BLADE : source.equals(ReplyAll.REPLY) ? ReplyAll.ID : source;
        return BuiltInRegistries.ITEM.getOptional(id).orElse(null);
    }
}
