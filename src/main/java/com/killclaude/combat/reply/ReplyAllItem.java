package com.killclaude.combat.reply;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.motion.Motions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Reply All (docs/m1b/arsenal.md §4b): every enemy shot a swing meets goes back to whoever fired it, and a copy to everyone
 * around them. LMB swings in front, RMB once all the way round.
 */
public class ReplyAllItem extends ActionItem {
    public ReplyAllItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        swing(player, secondary);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (secondaryTicks > 0) swing(player, true);
        else if (primaryTicks > 0) swing(player, false);
    }

    private void swing(ServerPlayer player, boolean round) {
        if (!ready(player)) return;
        attackCooldown(player, round ? ReplyTuning.ROUND_RECOVERY : ReplyTuning.INTERVAL);
        player.swing(InteractionHand.MAIN_HAND, true);
        Motions.play(player, round ? Motions.REPLY_ROUND : Motions.REPLY_SWEEP, 0);
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_SWING, player, null, null, 1.0, 0));
        ReplyAll.swing(player, round);
    }
}
