package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemServer.State;
import com.killclaude.items.fx.ItemFx;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** The passives that make the {@link Hotfix} better: Backport, Hot Reload and Rollback (COMBAT §2.9). */
final class HotfixPassives {
    private HotfixPassives() {}

    static void used(ServerPlayer player) {
        int backport = ItemServer.count(player, Passive.BACKPORT);
        if (backport > 0) {
            double each = Passive.BACKPORT.strength(backport) * ItemTuning.BACKPORT_HP;
            for (ServerPlayer friend : player.serverLevel().players()) {
                State s = ItemServer.state(friend);
                if (s == null || friend.isSpectator() || friend.distanceTo(player) > ItemTuning.BACKPORT_RANGE) continue;
                s.mend = s.mendTicks > 0 ? Math.max(s.mend, each) : each;
                s.mendTicks = ItemTuning.BACKPORT_SECONDS * 20;
                if (friend != player) ItemFx.heal(friend, player.position(), 0.3);
            }
            ProcFeed.show(player, Passive.BACKPORT);
            ItemFx.spot(player, Passive.BACKPORT);
        }
        int hot = ItemServer.count(player, Passive.HOT_RELOAD);
        State own = ItemServer.state(player);
        if (hot > 0 && own != null) {
            for (ItemStack stack : player.getInventory().items) if (GunKit.isGun(stack)) GunKit.fill(stack);
            PassiveTriggers.coolWands(player, ItemTuning.HOT_RELOAD_COOLS);
            own.hotTicks = (int) Math.round(Passive.HOT_RELOAD.strength(hot) * ItemTuning.HOT_RELOAD_TICKS);
            Passive.HOT_RELOAD.setHot(player, true);
            ProcFeed.show(player, Passive.HOT_RELOAD);
            ItemFx.sign(Passive.HOT_RELOAD, player);
            ItemFx.spot(player, Passive.HOT_RELOAD);
        }
    }

    static void tick(ServerPlayer player, State s) {
        if (s.mendTicks > 0 && s.mendTicks-- % 20 == 0) {
            Combat.api().heal(player, s.mend, "backport");
            KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, player.position().add(0, 0.2, 0), 4, 0.5, 0);
        }
        if (s.hotTicks > 0 && --s.hotTicks == 0) Passive.HOT_RELOAD.setHot(player, false);
    }

    /** Last of everything that changes a hit: whether it would still kill. */
    static void beforeDeath(ServerPlayer player, State s, DamageEvent hit) {
        int now = ItemServer.now(player);
        if (now < s.sparedUntil) {
            hit.amount = 0;
            return;
        }
        int copies = s.counts[Passive.ROLLBACK.ordinal()];
        if (copies == 0 || hit.amount < player.getHealth() + player.getAbsorptionAmount()) return;
        int charges = Hotfix.drain(player);
        if (charges == 0) return;
        hit.amount = 0;
        s.sparedUntil = now + ItemTuning.ROLLBACK_MERCY_TICKS;
        // Up to so much, never down to it. Combat's heal stops at full health.
        Combat.api().heal(player, charges * ItemTuning.ROLLBACK_HP * Passive.ROLLBACK.strength(copies) - player.getHealth(), "rollback");
        ItemFx.sign(player.serverLevel(), Passive.ROLLBACK, player.position(), player.position(), 0, 1, -1, 0);
        KitFx.sound(player, SoundEvents.TOTEM_USE, 0.6f, 1.5f);
        ProcFeed.show(player, Passive.ROLLBACK);
    }
}
