package com.killclaude.combat.melee;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The light and the noise of a hit, for everyone to see. It is drawn where it reaches. */
final class MeleeFx {
    private MeleeFx() {}

    static void hit(ServerPlayer player, Hit hit, float pitch, boolean full) {
        if (hit.shape == Hit.Shape.THRUST) {
            thrust(player, hit.reach);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, pitch + (hit.reach > MeleeTuning.THRUST_REACH ? -0.15f : 0));
            return;
        }
        boolean heavy = hit.hitStop > 3;
        switch (hit.way) {
            case FROM_RIGHT -> arc(player, hit.reach, -hit.width / 2, hit.width / 2, 0.4, heavy);
            case FROM_LEFT -> arc(player, hit.reach, hit.width / 2, -hit.width / 2, 0.4, heavy);
            case BOTH -> {
                arc(player, hit.reach, -hit.width / 2, hit.width / 2, 0.5, heavy);
                arc(player, hit.reach, hit.width / 2, -hit.width / 2, 0.5, heavy);
            }
            case DOWN -> down(player, hit.reach, full);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, pitch);
    }

    /** A line of light that shoots out ahead. */
    static void thrust(ServerPlayer player, double reach) {
        Vec3 look = player.getLookAngle(), from = player.getEyePosition().add(0, -0.45, 0);
        for (double d = 1.2; d <= reach; d += 0.3) KitFx.particles(player.serverLevel(), d > reach - 0.7 ? KitFx.TEAL_BIG : KitFx.TEAL_SMALL, from.add(look.scale(d)), 1, 0.01, 0);
    }

    /** From one side to the other in three ticks, falling by twice {@code slope}. */
    private static void arc(ServerPlayer player, double reach, double fromDeg, double toDeg, double slope, boolean heavy) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        int points = (int) Math.abs(toDeg - fromDeg) / (heavy ? 5 : 8);
        DustParticleOptions dust = heavy ? KitFx.TEAL_BIG : KitFx.TEAL;
        steps(player, 3, points, i -> {
            double f = i / (points - 1.0);
            Vec3 way = ahead.yRot((float) Math.toRadians(fromDeg + (toDeg - fromDeg) * f));
            Vec3 at = player.position().add(way.scale(reach * 0.88)).add(0, height + slope * (1 - 2 * f), 0);
            KitFx.particles(level, dust, at, 1, 0.01, 0);
            if (heavy) KitFx.particles(level, KitFx.TEAL, at.subtract(way.scale(reach * 0.25)), 1, 0.05, 0);
            if (i == points / 2) KitFx.particles(level, ParticleTypes.SWEEP_ATTACK, player.position().add(0, height, 0).add(way.scale(reach * 0.55)), 1, 0, 0);
        });
    }

    /** Down in front, and the floor jumps. */
    private static void down(ServerPlayer player, double reach, boolean full) {
        Vec3 ahead = KitTargeting.horizontalLook(player);
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(80 - i * 8);
            KitFx.particles(player.serverLevel(), KitFx.TEAL_BIG, player.position().add(ahead.scale(Math.cos(a) * reach * 0.8)).add(0, 0.2 + Math.sin(a) * 2.8, 0), 1, 0.02, 0);
        }
        for (double d = 1.5; d <= reach; d += 0.8) dig(player.serverLevel(), player.position().add(ahead.scale(d)), full ? 14 : 6);
        KitFx.sound(player, full ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, full ? 0.9f : 0.6f, full ? 0.8f : 1);
    }

    /** Once round, in as many ticks as until the next. */
    static void round(ServerPlayer player, double reach, int ticks, double turned) {
        ServerLevel level = player.serverLevel();
        steps(player, ticks, 24, i -> {
            double a = Math.toRadians(turned + i * 15);
            // Two swords, one across from the other.
            for (int side = -1; side <= 1; side += 2) {
                Vec3 way = new Vec3(Math.cos(a) * side, 0, Math.sin(a) * side);
                KitFx.particles(level, KitFx.TEAL, player.position().add(way.scale(reach * 0.88)).add(0, 1 + 0.25 * side, 0), 1, 0.02, 0);
            }
        });
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 1.4f);
    }

    /** The ground breaks open: cracks run out from the middle, and a ring of light over them. */
    static void broken(ServerPlayer player, double radius) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position();
        DelayedHits.repeat(1, 5, t -> {
            double r = radius * (t + 1) / 5;
            for (int i = 0; i < 36; i++) KitFx.particles(level, KitFx.TEAL_BIG, middle.add(Math.cos(i * Math.PI / 18) * r, 0.15, Math.sin(i * Math.PI / 18) * r), 1, 0.02, 0);
            for (int i = 0; i < 7; i++) dig(level, middle.add(Math.cos(i * 0.9 + t * 0.12) * r, 0, Math.sin(i * 0.9 + t * 0.12) * r), 9);
            return true;
        });
        KitFx.particles(level, ParticleTypes.EXPLOSION, middle.add(0, 0.3, 0), 1, 0, 0);
        KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, 0.7f);
        KitFx.sound(player, SoundEvents.GENERIC_EXPLODE.value(), 0.5f, 0.7f);
    }

    /** Crumbs of whatever the floor is there. */
    private static void dig(ServerLevel level, Vec3 at, int count) {
        BlockState floor = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
        if (!floor.isAir()) KitFx.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, floor), at.add(0, 0.2, 0), count, 0.25, 0.15);
    }

    /** Draws {@code points} over so many ticks, the first of them now. */
    private static void steps(ServerPlayer player, int ticks, int points, java.util.function.IntConsumer draw) {
        ServerLevel level = player.serverLevel();
        for (int t = 0; t < ticks; t++) {
            int from = t * points / ticks, to = (t + 1) * points / ticks;
            Runnable part = () -> {
                if (!player.isAlive() || player.level() != level) return;
                for (int i = from; i < to; i++) draw.accept(i);
            };
            if (t == 0) part.run();
            else DelayedHits.later(t, part);
        }
    }
}
