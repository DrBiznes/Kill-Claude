package com.killclaude.combat.spell;

import com.killclaude.items.Tier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * A tome: set up, then move and dodge. LMB sends out what keeps working, or is held for as long as it lasts
 * ({@link #channels}). What stays in the room goes through {@link Lasting}.
 */
public abstract class TomeSpell extends Spell {
    protected TomeSpell(String id, Tier tier) {
        super(id, tier);
    }

    @Override
    public final String style() {
        return "tome";
    }

    /** LMB is held: a ray or an arc that lasts as long as the button. */
    public boolean channels() {
        return false;
    }

    /** Its big spell is one the caster keeps up and points at for as long as it lasts. */
    public boolean sustains() {
        return false;
    }

    /** Move speed while channelling, as a multiplier. */
    public double channelSpeed() {
        return 1;
    }

    /** Every tick while held, {@code ticks} counting from 1. It paces itself, and casts ({@link Magic#cast}) when it should. */
    public void channel(ServerPlayer player, ItemStack stack, int ticks) {}
}
