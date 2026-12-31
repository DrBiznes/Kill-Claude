package com.killclaude.combat.spell;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** A wand in the hand: holding LMB keeps casting. */
public class WandItem extends SpellItem {
    public WandItem(Properties properties, WandSpell spell) {
        super(properties, spell);
    }

    @Override
    protected void primary(ServerPlayer player, ItemStack stack) {
        if (ready(player)) basic(player, stack);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (primaryTicks > 1) primary(player, stack);
    }

    /** The wand's animations go here: BASIC and BIG. */
    @Override
    protected void pose(ServerPlayer player, Pose pose) {
        super.pose(player, pose);
    }
}
