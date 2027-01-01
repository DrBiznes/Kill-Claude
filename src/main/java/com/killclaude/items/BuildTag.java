package com.killclaude.items;

import com.killclaude.combat.loot.WeaponLoot;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

/**
 * What a weapon is, and whom an item suits (docs/TIERS.md §6a). An item suits someone whose weapons share a tag with it.
 * Only a hint for choosing between items: whether one does anything at all for a player is {@link Passive#useful}.
 */
public enum BuildTag {
    /** Guns, and what helps them. */
    GUN,
    /** Wands, and what helps them. */
    /** Wands, staffs and tomes. */
    MAGIC,
    /** Blades and thrown weapons. */
    MELEE,
    /** Many hits in a short time. */
    RAPID,
    /** Few hits, each a big one. */
    HEAVY,
    /** Hits several enemies at once. */
    AREA,
    /** Better the more often, or the better, you crit. */
    CRIT,
    /** Goes off by chance: better with many hits, and with luck. */
    CHANCE,
    /** Leaves something on enemies (bleeding, fire, cold, a mark), or makes use of it. */
    EFFECT,
    /** For fighting in the air. */
    AIR,
    /** For moving fast. */
    SPEED,
    /** More health, or less damage taken. */
    TANKY,
    /** Gives health back. */
    HEALING;

    /** At least one, so that nothing new can be left without. */
    public static Set<BuildTag> of(BuildTag first, BuildTag... rest) {
        return Collections.unmodifiableSet(EnumSet.of(first, rest));
    }

    /** The tags of anything a player can carry; none for what has no tier (supplies, healing, hearts, tools). */
    public static Set<BuildTag> of(ItemStack stack) {
        if (stack.isEmpty()) return Set.of();
        if (stack.getItem() instanceof PassiveItem item) return item.passive().tags;
        return WeaponLoot.tags(stack);
    }
}
