package com.killclaude.combat.thrown;

import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * The Chakram (docs/m1b/arsenal.md §4). LMB throws, RMB recalls. While it's out the hotbar shows a
 * cooldown and LMB does nothing; catching it while airborne clears the cooldown at once.
 */
public class ChakramItem extends ActionItem {
    public ChakramItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        ChakramEntity live = ChakramEntity.live(player);
        if (secondary) {
            if (live != null) live.recall();
            return;
        }
        if (live != null || !ready(player)) return;
        ChakramEntity.throwFrom(player);
        // The "out" cooldown: cleared or shortened on the catch.
        player.getCooldowns().addCooldown(this, ThrownTuning.CHAKRAM_MAX_TICKS);
        player.swing(InteractionHand.MAIN_HAND, true);
        KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 0.8f, 1.5f);
    }

    static void caught(ServerPlayer player, boolean airborne) {
        ChakramItem item = ThrownModule.CHAKRAM.get();
        if (airborne) {
            player.getCooldowns().removeCooldown(item);
            KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.2f, 1.8f);
            KitFx.particles(player.serverLevel(), KitFx.TEAL_BIG, player.position().add(0, 1, 0), 10, 0.3, 0.05);
        } else {
            player.getCooldowns().addCooldown(item, ThrownTuning.CHAKRAM_CATCH_RECOVERY);
            KitFx.sound(player, SoundEvents.ITEM_PICKUP, 0.6f, 1.4f);
        }
    }

    static void lost(ServerPlayer player) {
        player.getCooldowns().removeCooldown(ThrownModule.CHAKRAM.get());
    }
}
