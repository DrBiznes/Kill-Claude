package com.killclaude.combat.spell;

import com.killclaude.motion.Motions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** A tome in the hand: casts that keep working, or a ray or arc for as long as LMB is held. */
public class TomeItem extends SpellItem {
    /** How long {@code magic_tome_sustain} is. */
    private static final int SUSTAIN_TICKS = 76;

    private final TomeSpell tome;

    public TomeItem(Properties properties, TomeSpell spell) {
        super(properties, spell);
        this.tome = spell;
    }

    @Override
    protected void primary(ServerPlayer player, ItemStack stack) {
        // A channel runs from heldTick.
        if (!tome.channels() && ready(player)) basic(player, stack);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (!tome.channels()) {
            if (primaryTicks > 1) primary(player, stack);
            return;
        }
        // The speed is only touched by a channel that slows: a big spell may be holding its own slow.
        boolean slows = tome.channelSpeed() < 1;
        if (primaryTicks == 0 || !ready(player)) {
            if (slows) Magic.freeCaster(player);
            letGo(player);
            return;
        }
        if (slows) Magic.slowCaster(player, tome.channelSpeed());
        tome.channel(player, stack, primaryTicks);
        pose(player, Pose.CHANNEL);
    }

    @Override
    public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
        if (!tome.channels() || secondary) return;
        if (tome.channelSpeed() < 1) Magic.freeCaster(player);
        letGo(player);
    }

    /** Ends what holding the book keeps up, a channel or a great spell that needs it. */
    @Override
    public void deselected(ServerPlayer player) {
        Magic.freeCaster(player);
        // A great spell it was keeping up ends with it, and so does the arm that pointed at it.
        if (tome.sustains() && busy(player)) Motions.stop(player);
        super.deselected(player);
    }

    @Override
    protected void big(ServerPlayer player) {
        if (!tome.sustains()) {
            super.big(player);
            return;
        }
        motion(player, "sustain", 0);
        busyFor(player, SUSTAIN_TICKS);
    }
}
