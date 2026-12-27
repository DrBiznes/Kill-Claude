package com.killclaude.combat.shove;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Force Push (docs/m1b/arsenal.md): LMB shoves everything in front, again and again while held. RMB winds up, and letting go
 * at full strength shoves farther and harder ({@code --force}).
 */
public class ForcePushItem extends ActionItem {
    public ForcePushItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (secondary) KitFx.sound(player, SoundEvents.PISTON_CONTRACT, 0.5f, 0.8f);
        else shove(player, false);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (secondaryTicks > 0) {
            if (secondaryTicks == charge(player)) KitFx.sound(player, SoundEvents.PISTON_EXTEND, 0.6f, 1.8f);
            if (secondaryTicks >= charge(player) && secondaryTicks % 3 == 0) {
                KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, player.getEyePosition().add(player.getLookAngle().scale(1.1)).add(0, -0.4, 0), 2, 0.2, 0);
            }
        } else if (primaryTicks > 0) {
            shove(player, false);
        }
    }

    @Override
    public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
        // Let go early, it is a plain shove: a tap always does something.
        if (secondary) shove(player, heldTicks >= charge(player));
    }

    private static int charge(ServerPlayer player) {
        return Math.max(1, (int) Math.round(ShoveTuning.CHARGE / Math.max(0.1, Combat.api().stats(player).get(Stat.ATTACK_SPEED))));
    }

    private void shove(ServerPlayer player, boolean force) {
        if (!ready(player)) return;
        attackCooldown(player, force ? ShoveTuning.FORCE_RECOVERY : ShoveTuning.INTERVAL);
        player.swing(InteractionHand.MAIN_HAND, true);
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_SWING, player, null, null, 1.0, 0));
        Shove.shove(player, force);
    }
}
