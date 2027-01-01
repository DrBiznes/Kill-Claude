package com.killclaude.combat.melee;

import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.LegendaryFx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The light and the noise of a Legendary's hit of the chain ({@link MeleeFx#hit}), in sprites. */
final class LegendaryHit {
    private LegendaryHit() {}

    static void hit(ServerPlayer player, Palette c, Hit hit, float pitch, boolean full) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        if (hit.shape == Hit.Shape.THRUST) {
            LegendaryFx.thrust(player, c, hit.reach);
            Vec3 tip = player.getEyePosition().add(0, -0.45, 0).add(player.getLookAngle().scale(hit.reach));
            LegendaryFx.burst(level, c, tip, 14, 1.4, 9);
            LegendaryFx.ring(level, c, player.position().add(ahead.scale(hit.reach * 0.8)), 1.4, 9);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, pitch + (hit.reach > MeleeTuning.THRUST_REACH ? -0.15f : 0));
            return;
        }
        boolean heavy = hit.hitStop > 3;
        Fx.Way way = Fx.way(hit.way);
        double arc = hit.way == Hit.Way.DOWN ? 0 : hit.width;
        LegendaryFx.slash(player, c, hit.reach, arc, way, heavy);
        // A second, wider blade of light behind it.
        double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        LegendaryFx.slash(level, c, player.getId(), player.position().add(0, height - 0.3, 0), ahead, hit.reach * 1.2, arc, way, false, 12);
        LegendaryFx.burst(level, c, player.position().add(ahead.scale(hit.reach * 0.85)).add(0, 0.9, 0), 14, 1.6, 10);
        if (hit.way == Hit.Way.DOWN) {
            LegendaryFx.crack(level, c, player.position().add(ahead.scale(1.2)), player.position().add(ahead.scale(hit.reach)), full ? 22 : 14);
            for (double d = 1.5; d <= hit.reach; d += 1.4) MeleeFx.dig(level, player.position().add(ahead.scale(d)), full ? 14 : 6);
            if (full) LegendaryFx.ring(level, c, player.position().add(ahead.scale(hit.reach * 0.7)), 2.2, 10);
            KitFx.sound(player, full ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, full ? 0.9f : 0.6f, full ? 0.8f : 1);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, pitch);
    }
}
