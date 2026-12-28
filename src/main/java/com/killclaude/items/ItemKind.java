package com.killclaude.items;

import com.killclaude.combat.gun.GunKit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What an item is to the player who carries it (docs/COMBAT_AND_ITEMS.md §2). It decides where the item may go, and
 * {@link PackRules} is the only place that says where that is. An item class of ours says its kind by implementing
 * {@link Kinded}; what has no class of its own is told apart in {@link #of(ItemStack)}. Safe on both sides.
 */
public enum ItemKind {
    /** What you fight with all the time: blades, guns, wands, thrown and summoning weapons. */
    WEAPON(true, false),
    /** Used up when you use it: healing, food, scrolls, grenades, heart containers. */
    CONSUMABLE(true, false),
    /** Stays with you and has charges or a long recharge: spellbooks. */
    UTILITY(true, false),
    /** Opens the way: Hookshot, Tool Use. */
    TOOL(true, false),
    /** Fed to a weapon out of the pack. */
    AMMO(false, true),
    /** Works by being carried and does nothing in the hand: passives, Heart Pieces, gun modifiers. */
    PASSIVE(false, true),
    /** Everything else, such as wool and the hub's cards. No rule: it can go anywhere. */
    OTHER(true, true);

    /** Whether it can lie on the hotbar and in the offhand. */
    public final boolean inHand;
    /** Whether it can lie in the pack. */
    public final boolean inPack;

    ItemKind(boolean inHand, boolean inPack) {
        this.inHand = inHand;
        this.inPack = inPack;
    }

    /** An item that knows its kind. */
    public interface Kinded {
        ItemKind kind();
    }

    /**
     * An item that stays with whoever has it: thrown out, it goes straight back ({@link PackRules#init}). Only with no slot
     * left does it fall, and then it lies there as any other.
     */
    public interface Bound {}

    public static ItemKind of(ItemStack stack) {
        if (stack.isEmpty()) return OTHER;
        Item item = stack.getItem();
        if (item instanceof Kinded kinded) return kinded.kind();
        if (GunKit.isGun(stack)) return WEAPON;
        if (GunKit.isBullet(stack)) return AMMO;
        if (GunKit.isModifier(stack) || stack.is(ItemModule.HEART_PIECE.get())) return PASSIVE;
        if (stack.has(DataComponents.FOOD)) return CONSUMABLE;
        return OTHER;
    }
}
