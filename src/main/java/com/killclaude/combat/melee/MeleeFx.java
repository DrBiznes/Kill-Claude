package com.killclaude.combat.melee;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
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

    /** The chain of the hook, from the hand to its end. */
    static void chain(ServerPlayer player, Vec3 to) {
        Vec3 from = player.getEyePosition().add(0, -0.5, 0).add(player.getLookAngle().scale(0.8)), way = to.subtract(from);
        int links = (int) Math.max(1, way.length() / 0.45);
        for (int i = 1; i <= links; i++) KitFx.particles(player.serverLevel(), i == links ? KitFx.TEAL_BIG : KitFx.TEAL_SMALL, from.add(way.scale(i / (double) links)), 1, 0, 0);
    }

    /** From below, up and away. */
    static void banned(ServerPlayer player, double reach) {
        Vec3 ahead = KitTargeting.horizontalLook(player), side = new Vec3(-ahead.z, 0, ahead.x);
        for (int i = 0; i < 22; i++) {
            double a = Math.toRadians(-20 + i * 6);
            Vec3 at = player.position().add(ahead.scale(Math.cos(a) * reach * 0.85)).add(0, 0.8 + Math.sin(a) * 2.2, 0);
            for (int across = -1; across <= 1; across++) KitFx.particles(player.serverLevel(), KitFx.TEAL_BIG, at.add(side.scale(across * 0.3)), 1, 0.03, 0);
        }
        dig(player.serverLevel(), player.position().add(ahead.scale(1.5)), 16);
        KitFx.sound(player, SoundEvents.MACE_SMASH_AIR, 1, 0.7f);
        KitFx.sound(player, SoundEvents.ANVIL_LAND, 0.5f, 0.8f);
    }

    /** Somebody has met a wall. */
    static void wall(LivingEntity target) {
        ServerLevel level = (ServerLevel) target.level();
        Vec3 at = target.getBoundingBox().getCenter();
        KitFx.particles(level, ParticleTypes.EXPLOSION, at, 1, 0, 0);
        KitFx.particles(level, KitFx.TEAL_BIG, at, 18, 0.5, 0.1);
        KitFx.sound(level, at, SoundEvents.ANVIL_LAND, 0.7f, 1.3f);
    }

    /** A thin ring of light at once, and a line through everybody whom it will turn out to have cut. */
    static void drawn(ServerPlayer player, double reach, List<LivingEntity> targets, boolean sharp) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position().add(0, 1.1, 0);
        for (int i = 0; i < 72; i++) {
            Vec3 way = new Vec3(Math.cos(i * Math.PI / 36), 0, Math.sin(i * Math.PI / 36));
            KitFx.particles(level, KitFx.TEAL, middle.add(way.scale(reach)), 1, 0, 0);
            if (sharp) KitFx.particles(level, KitFx.TEAL_BIG, middle.add(way.scale(reach * 0.6)), 1, 0, 0);
        }
        for (LivingEntity target : targets) {
            Vec3 at = target.getBoundingBox().getCenter(), from = KitTargeting.away(player, target), across = new Vec3(-from.z, 0.5, from.x).normalize();
            double half = target.getBbWidth() * 0.5 + 0.9;
            for (double d = -half; d <= half; d += 0.15) KitFx.particles(level, KitFx.TEAL_SMALL, at.add(across.scale(d)), 1, 0, 0);
            KitFx.particles(level, ParticleTypes.SWEEP_ATTACK, at, 1, 0, 0);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 2);
        KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6f, 1.9f);
    }

    /** Cuts as long as the whole ring, one after another until the hits show: nobody saw the sword move. */
    static void storm(ServerPlayer player, double reach, int ticks, boolean sharp) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position();
        int cuts = sharp ? 3 : 2;
        DelayedHits.repeat(1, ticks, t -> {
            for (int c = 0; c < cuts; c++) {
                double a = player.getRandom().nextDouble() * Math.PI * 2, b = a + Math.PI + player.getRandom().nextGaussian() * 0.5;
                Vec3 from = middle.add(Math.cos(a) * reach, 0.4 + player.getRandom().nextDouble() * 2.6, Math.sin(a) * reach);
                Vec3 to = middle.add(Math.cos(b) * reach, 0.4 + player.getRandom().nextDouble() * 2.6, Math.sin(b) * reach);
                BigFx.line(level, from, to, sharp ? KitFx.TEAL_BIG : KitFx.TEAL, 0.35);
            }
            KitFx.sound(level, middle, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 1.6f + t * 0.05f);
            return true;
        });
        if (sharp) BigFx.shockwave(level, middle.add(0, 0.15, 0), 1, reach, ticks, KitFx.TEAL_BIG);
    }

    /** The star over the blade: dark, with a rim of light, and everything winds in on it. */
    static void star(ServerPlayer player, Vec3 star, double reach, double part) {
        ServerLevel level = player.serverLevel();
        BigFx.ball(level, star, 0.4 + part * 1.1, BigFx.DARK, 14);
        BigFx.ring(level, star, 1 + part * 1.6, KitFx.TEAL_BIG, part * 9);
        BigFx.whirl(level, player.position().add(0, 0.2, 0), reach, part, BigFx.DARK_SMALL);
        BigFx.whirl(level, player.position().add(0, 0.25, 0), reach * 0.97, part + 0.04, KitFx.TEAL);
    }

    /** The blade is down and the star with it. */
    static void collapsed(ServerPlayer player, Vec3 at, double radius, double reach) {
        ServerLevel level = player.serverLevel();
        BigFx.shockwave(level, at.add(0, 0.15, 0), 1, reach, 8, BigFx.TEAL_HUGE);
        BigFx.shockwave(level, at.add(0, 0.4, 0), 0.5, radius, 5, BigFx.DARK_SMALL);
        BigFx.pillar(level, at, 14, 0.8, BigFx.TEAL_HUGE);
        BigFx.ball(level, at.add(0, 1, 0), radius * 0.5, BigFx.DARK, 36);
        KitFx.particles(level, ParticleTypes.EXPLOSION_EMITTER, at.add(0, 0.5, 0), 1, 0, 0);
        KitFx.sound(level, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.4f, 0.5f);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.2f, 0.5f);
        KitFx.sound(level, at, SoundEvents.WARDEN_SONIC_BOOM, 0.9f, 0.6f);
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
