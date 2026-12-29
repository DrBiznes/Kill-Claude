package com.killclaude.combat.reply;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.motion.Motions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Reply All (docs/m1b/arsenal.md §4b): every enemy shot a swing meets goes back to whoever fired it, and a copy to everyone
 * around them. LMB swings in front, RMB once all the way round. RMB kept down goes on turning: every shot that comes near is
 * kept, and all of them go back at once when it is let go.
 */
public class ReplyAllItem extends ActionItem {
    public ReplyAllItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    /** What the glaive keeps while RMB stays down: who sent each shot, null for one whose sender is unknown. */
    private static final class Kept {
        int age;
        final List<LivingEntity> senders = new ArrayList<>();
    }

    private static final Map<UUID, Kept> KEPT = new HashMap<>();

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (swing(player, secondary) && secondary) KEPT.put(player.getUUID(), new Kept());
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        Kept kept = KEPT.get(player.getUUID());
        if (kept != null) {
            if (secondaryTicks > 0 && kept.age++ < ReplyTuning.HOLD_TICKS) {
                if (kept.age % 12 == 0) {
                    player.swing(InteractionHand.MAIN_HAND, true);
                    Motions.play(player, Motions.REPLY_ROUND, 0);
                }
                ReplyAll.keep(player, kept.senders, kept.age);
                return;
            }
            KEPT.remove(player.getUUID());
            if (!kept.senders.isEmpty()) {
                ReplyAll.send(player, kept.senders);
                rechargeCooldown(player, ReplyTuning.SEND_RECHARGE);
            }
            return;
        }
        if (secondaryTicks > 0) press(player, stack, true);
        else if (primaryTicks > 0) swing(player, false);
    }

    /** Whatever it kept is lost with it. */
    @Override
    public void deselected(ServerPlayer player) {
        KEPT.remove(player.getUUID());
    }

    private boolean swing(ServerPlayer player, boolean round) {
        if (!ready(player)) return false;
        attackCooldown(player, round ? ReplyTuning.ROUND_RECOVERY : ReplyTuning.INTERVAL);
        player.swing(InteractionHand.MAIN_HAND, true);
        Motions.play(player, round ? Motions.REPLY_ROUND : Motions.REPLY_SWEEP, 0);
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_SWING, player, null, null, 1.0, 0));
        ReplyAll.swing(player, round);
        return true;
    }
}
