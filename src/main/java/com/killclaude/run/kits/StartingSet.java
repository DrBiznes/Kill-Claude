package com.killclaude.run.kits;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.items.ItemModule;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Starting item sets (COMBAT §2.1). There are no classes: a set is only what is in your inventory at
 * the Gate: one weapon, the Hotfix, a Scroll of Interrupt and a bit of food, with no label, stats or restrictions. Everything
 * else is found during the run (RoR2 / Isaac style). Picked from a pedestal in the Armory (M6); for
 * now with {@code /killclaude arena <set>} and the playground's Kits console.
 */
public enum StartingSet {
    BLADE("duelist"),
    /** The Blackpowder Revolver and a good supply of bullets; after that the Pacer keeps it fed. */
    REVOLVER("gunslinger"),
    WAND("mage"),
    CHAKRAM("thrower");

    /** Enough until the first chests and the canteen. */
    public static final int BREAD = 4;

    /** The old class name, still accepted by the command so older buttons keep working. */
    public final String legacyId;

    StartingSet(String legacyId) {
        this.legacyId = legacyId;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** What this set's weapon is: chests favour more of it. */
    public WeaponLoot.Kind sort() {
        return switch (this) {
            case BLADE, CHAKRAM -> WeaponLoot.Kind.MELEE_THROWN;
            case REVOLVER -> WeaponLoot.Kind.GUN;
            case WAND -> WeaponLoot.Kind.WAND;
        };
    }

    public Component displayName() {
        return Component.translatable("killclaude.set." + id());
    }

    /** How it plays, in a sentence or two. */
    public Component describe() {
        return Component.translatable("killclaude.set." + id() + ".desc");
    }

    public static @Nullable StartingSet byId(String id) {
        for (StartingSet set : values()) {
            if (set.id().equals(id) || set.legacyId.equals(id)) return set;
        }
        return null;
    }

    /** What it starts with, for looking at: one stack of each thing, however many it takes to carry them. */
    public List<ItemStack> shown() {
        List<ItemStack> one = new ArrayList<>();
        for (ItemStack stack : startingItems()) {
            ItemStack same = one.stream().filter(had -> ItemStack.isSameItemSameComponents(had, stack)).findFirst().orElse(null);
            if (same == null) one.add(stack.copy());
            else same.grow(stack.getCount());
        }
        return one;
    }

    /** Starting items in hotbar order, slot 0 first. */
    public List<ItemStack> startingItems() {
        List<ItemStack> items = new ArrayList<>();
        switch (this) {
            case BLADE -> BuiltInRegistries.ITEM.getOptional(KcIds.BLADE).ifPresentOrElse(item -> items.add(new ItemStack(item)),
                    () -> KillClaude.LOGGER.warn("Starting item {} is not registered", KcIds.BLADE));
            case REVOLVER -> items.add(GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER));
            case WAND -> items.add(new ItemStack(SpellModule.SPARK_WAND.get()));
            case CHAKRAM -> items.add(new ItemStack(ThrownModule.CHAKRAM.get()));
        }
        items.add(new ItemStack(ItemModule.HOTFIX.get()));
        items.add(new ItemStack(SpellModule.SCROLL_OF_INTERRUPT.get()));
        if (this == REVOLVER) items.addAll(GunKit.bullets(GunTuning.STARTING_BULLETS));
        items.add(new ItemStack(Items.BREAD, BREAD));
        items.removeIf(ItemStack::isEmpty);
        return items;
    }
}
