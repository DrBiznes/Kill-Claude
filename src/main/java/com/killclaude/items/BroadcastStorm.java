package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.items.ItemServer.State;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Broadcast Storm (docs/COMBAT_AND_ITEMS.md §3c): lightning from the player to whoever is near, as long as it lasts, then a rest. It starts
 * only when there is somebody to strike, so none of it is wasted on the way. Every Chain of Thought lets it reach one more.
 */
final class BroadcastStorm {
    private BroadcastStorm() {}

    static void tick(ServerPlayer player, State s) {
        int copies = s.counts[Passive.BROADCAST_STORM.ordinal()], now = ItemServer.now(player);
        if (copies == 0 || !player.isAlive() || player.isSpectator() || now < s.stormRestsUntil || now % ItemTuning.STORM_EVERY != 0) return;
        Vec3 from = player.position().add(0, 1.3, 0);
        List<LivingEntity> near = Procs.near(player, from, ItemTuning.STORM_RANGE, player::hasLineOfSight);
        if (now >= s.stormUntil) {
            // Over, or not begun yet.
            if (near.isEmpty()) return;
            s.stormUntil = now + ItemTuning.STORM_TICKS;
            ProcFeed.show(player, Passive.BROADCAST_STORM);
            KitFx.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.9f, 1.5f);
            ItemFx.spot(player, Passive.BROADCAST_STORM, true);
            ItemFx.jumpRing(player.serverLevel(), player.position().add(0, 1.3, 0), ItemTuning.STORM_RANGE);
        }
        // The last beat: from here it rests.
        if (now + ItemTuning.STORM_EVERY >= s.stormUntil) s.stormRestsUntil = s.stormUntil + ItemTuning.STORM_REST;
        if (near.isEmpty()) return;
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.4f, 1.9f);
        int most = ItemTuning.STORM_TARGETS + s.counts[Passive.CHAIN_OF_THOUGHT.ordinal()] + Wave.moreJumps(s);
        double damage = ItemTuning.STORM_DAMAGE * Passive.BROADCAST_STORM.strength(copies);
        near.stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(player))).limit(most).toList().forEach(enemy -> {
            ItemFx.boltFrom(player, Passive.BROADCAST_STORM, enemy, true);
            Combat.api().damage(Procs.hit(player, enemy, Passive.BROADCAST_STORM, DamageEvent.Kind.RANGED, damage).hitStop(0).proc(ItemTuning.STORM_PROC, 1));
        });
    }
}
