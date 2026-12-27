package com.killclaude.combat.thrown;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * The Chakram weapon class (docs/m1b/arsenal.md §4). Every tier is one of these with its own
 * {@link ChakramStats} and item art. LMB throws; RMB recalls. While it's out the hotbar icon goes
 * hollow. It always comes back and is caught on its own (then a short recovery), but pressing LMB
 * while it's in the catch window on the way back is a Perfect catch: caught and rethrown at once.
 */
public class ChakramItem extends ActionItem {
    private final ChakramStats stats;

    public ChakramItem(ChakramStats stats, Properties properties) {
        super(properties);
        this.stats = stats;
    }

    public ChakramStats stats() {
        return stats;
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        ChakramEntity live = ChakramEntity.live(player, this);
        if (secondary) {
            if (live != null) live.recall();
            return;
        }
        if (live != null) {
            if (live.tryPerfectCatch()) live.perfectNow(player);
            return;
        }
        if (!ready(player)) return;
        launch(player);
    }

    private void launch(ServerPlayer player) {
        ChakramEntity.throwFrom(player, this);
        player.swing(InteractionHand.MAIN_HAND, true);
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_SWING, player, null, null, 1.0, 0));
        KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 0.8f, 1.5f);
    }

    /** It reached you on its own: a short recovery before the next throw. */
    void caught(ServerPlayer player) {
        attackCooldown(player, stats.catchRecovery());
        KitFx.sound(player, SoundEvents.ITEM_PICKUP, 0.7f, 1.3f);
    }

    /** Timed LMB on the way back: no recovery, thrown again along your look right now. */
    void perfectCatch(ServerPlayer player) {
        player.getCooldowns().removeCooldown(this);
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.4f, 1.8f);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 1.9f);
        KitFx.particles(player.serverLevel(), KitFx.TEAL_BIG, player.getEyePosition().add(player.getLookAngle().scale(0.8)), 14, 0.3, 0.08);
        launch(player);
    }

    void lost(ServerPlayer player) {
        player.getCooldowns().removeCooldown(this);
    }
}
