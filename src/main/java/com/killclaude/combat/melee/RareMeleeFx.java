package com.killclaude.combat.melee;

import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.RareFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** A Rare weapon's hit of the chain: what {@link MeleeFx#hit} draws for the higher tiers, sent through {@link RareFx}. */
final class RareMeleeFx {
    private RareMeleeFx() {}

    static void hit(ServerPlayer player, Palette c, Hit hit, float pitch, boolean full) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        if (hit.shape == Hit.Shape.THRUST) {
            RareFx.thrust(player, c, hit.reach);
            Vec3 tip = player.getEyePosition().add(0, -0.45, 0).add(player.getLookAngle().scale(hit.reach));
            RareFx.burst(level, c, tip, 7, 0.8, 9);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, pitch + (hit.reach > MeleeTuning.THRUST_REACH ? -0.15f : 0));
            return;
        }
        RareFx.slash(player, c, hit.reach, hit.way == Hit.Way.DOWN ? 0 : hit.width, Fx.way(hit.way), hit.hitStop > 3);
        RareFx.burst(level, c, player.position().add(ahead.scale(hit.reach * 0.85)).add(0, 0.9, 0), 6, 0.9, 10);
        if (hit.way == Hit.Way.DOWN) {
            RareFx.crack(level, c, player.position().add(ahead.scale(1.2)), player.position().add(ahead.scale(hit.reach)), full ? 22 : 14);
            for (double d = 1.5; d <= hit.reach; d += 1.4) MeleeFx.dig(level, player.position().add(ahead.scale(d)), full ? 14 : 6);
            if (full) RareFx.ring(level, c, player.position().add(ahead.scale(hit.reach * 0.7)), 2.2, 10);
            KitFx.sound(player, full ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, full ? 0.9f : 0.6f, full ? 0.8f : 1);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, pitch);
    }
}
