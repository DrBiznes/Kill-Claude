package com.killclaude.run.classes;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunTuning;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Starting classes (COMBAT §2.1). A class only decides the starting weapon plus one small item; it is
 * picked in the Armory (M6), and for now with {@code /killclaude arena <class>}. Every class also starts
 * with 1 Scroll of Interrupt once scrolls exist (later in M1b).
 */
public enum StartingClass {
    /** Blade. */
    DUELIST(true),
    /** Blackpowder Revolver (never runs out) + 1 random common modifier, as an item to install with G. */
    GUNSLINGER(true),
    /** Spark Wand + 1 Pulse scroll. Not built yet (M1b spell slice). */
    MAGE(false),
    /** Chakram. Not built yet (M1b). */
    THROWER(false),
    /** Unlockable (challenge): Repeater. */
    ENGINEER(true);

    private final boolean available;

    StartingClass(boolean available) {
        this.available = available;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("killclaude.class." + id());
    }

    /** False while the class's starting weapon isn't built; the command refuses it. */
    public boolean available() {
        return available;
    }

    /** Starting items in hotbar order, slot 0 first. */
    public List<ItemStack> startingItems(RandomSource random) {
        List<ItemStack> items = new ArrayList<>();
        switch (this) {
            case DUELIST -> add(items, KcIds.BLADE);
            case GUNSLINGER -> {
                items.add(GunKit.starterGun(GunTuning.BLACKPOWDER_REVOLVER));
                items.add(GunKit.randomCommonModifier(random));
            }
            case ENGINEER -> add(items, KcIds.REPEATER);
            case MAGE, THROWER -> {}
        }
        items.removeIf(ItemStack::isEmpty);
        return items;
    }

    private static void add(List<ItemStack> items, ResourceLocation id) {
        BuiltInRegistries.ITEM.getOptional(id).ifPresentOrElse(item -> items.add(new ItemStack(item)),
                () -> KillClaude.LOGGER.warn("Class item {} is not registered", id));
    }
}
