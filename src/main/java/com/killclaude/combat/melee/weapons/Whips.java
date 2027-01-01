package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** What the whips share: how a hit of the chain is drawn, and the noise a whip makes. */
final class Whips {
    private Whips() {}

    /** A hit of the chain as a lash: across for a sweep, over the head for a blow from above. */
    static void draw(ServerPlayer player, Palette c, Fx.Lash lash, Hit hit) {
        Fx.Stroke stroke = hit.way == Hit.Way.DOWN ? Fx.Stroke.OVERHEAD : hit.way == Hit.Way.FROM_LEFT ? Fx.Stroke.FROM_LEFT : Fx.Stroke.FROM_RIGHT;
        boolean big = hit.way == Hit.Way.DOWN;
        Fx.lash(player, c, lash, stroke, KitTargeting.horizontalLook(player), hit.reach, stroke == Fx.Stroke.OVERHEAD ? 0 : hit.width + 20, big, 12);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, big ? 1.1f : 1.6f);
        crack(player, big ? 1.5f : 1.9f);
    }

    static void crack(ServerPlayer player, float pitch) {
        KitFx.sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 0.45f, pitch);
    }

    /** How far off somebody stands, along the floor. */
    static double off(ServerPlayer player, LivingEntity target) {
        return Math.hypot(target.getX() - player.getX(), target.getZ() - player.getZ());
    }

    /** About where the hand is. */
    static Vec3 hand(ServerPlayer player) {
        Vec3 ahead = KitTargeting.horizontalLook(player);
        return player.position().add(ahead.scale(0.45)).add(new Vec3(-ahead.z, 0, ahead.x).scale(0.42)).add(0, player.getBbHeight() * 0.55, 0);
    }
}
