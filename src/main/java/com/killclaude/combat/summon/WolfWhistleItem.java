package com.killclaude.combat.summon;

import com.killclaude.combat.arsenal.ActionItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Wolf Whistle (COMBAT §2.3b, docs/m1b/arsenal.md §4b): LMB summons a wolf companion. Up to
 * {@link SummonTuning#CAP} per player; at the cap the oldest is replaced by a fresh one.
 */
public class WolfWhistleItem extends ActionItem {
    public WolfWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary || !ready(player)) return;
        SummonModule.summonWolf(player);
        rechargeCooldown(player, SummonTuning.WHISTLE_COOLDOWN);
        player.swing(InteractionHand.MAIN_HAND, true);
    }
}
