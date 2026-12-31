package com.killclaude.combat.spell;

import com.killclaude.items.Tier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * A staff: heavy and committed. LMB is one cast repeated, a chain of casts that ends in a finisher ({@link #chain}), or a charge
 * held and let go ({@link #charges}).
 */
public abstract class StaffSpell extends Spell {
    protected StaffSpell(String id, Tier tier) {
        super(id, tier);
    }

    @Override
    public final String style() {
        return "staff";
    }

    // --- chains ---------------------------------------------------------------------------------

    /** Casts in the chain, the last of them the finisher. 1 for no chain. */
    public int chain() {
        return 1;
    }

    /** Ticks after the next cast was allowed in which the chain goes on; later it starts over. */
    public int chainGap() {
        return 14;
    }

    /** Cast {@code step} of the chain, from 0; {@code chain() - 1} is the finisher. */
    public void step(ServerPlayer player, ItemStack stack, int step) {
        attack(player, stack);
    }

    /** Ticks until the next cast after this one. */
    public int stepCooldown(int step) {
        return cooldown();
    }

    // --- charges --------------------------------------------------------------------------------

    /** LMB is held to gather and let go to cast. */
    public boolean charges() {
        return false;
    }

    /** Every tick while it gathers, {@code held} counting from 1. */
    public void charging(ServerPlayer player, int held) {}

    /** Let go after {@code held} ticks. {@link #cooldown} follows. */
    public void loose(ServerPlayer player, ItemStack stack, int held) {}
}
