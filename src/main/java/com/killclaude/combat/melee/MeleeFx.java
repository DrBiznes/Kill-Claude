package com.killclaude.combat.melee;

import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapons;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import net.minecraft.world.item.ItemStack;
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

    /**
     * The trail of a hit of the chain, in the weapon's colours ({@link #palette}). A higher tier's is grander by itself: a Rare one flings
     * pixels off its end, a Legendary one has a second, wider blade of light behind it.
     */
    static void hit(ServerPlayer player, MeleeItem weapon, Hit hit, float pitch, boolean full) {
        Palette c = palette(weapon);
        Tier tier = ItemTiers.byRarity(new ItemStack(weapon).getRarity());
        boolean rare = tier.ordinal() >= Tier.RARE.ordinal(), legendary = tier == Tier.LEGENDARY;
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        MeleeWeapon own = MeleeWeapons.get(weapon.id().getPath());
        if (own != null && own.drawsSwing(player, hit)) return;
        if (hit.shape == Hit.Shape.THRUST) {
            Fx.thrust(player, c, hit.reach);
            Vec3 tip = player.getEyePosition().add(0, -0.45, 0).add(player.getLookAngle().scale(hit.reach));
            if (rare) Fx.burst(level, c, tip, legendary ? 14 : 7, legendary ? 1.4 : 0.8, 9);
            if (legendary) Fx.ring(level, c, player.position().add(ahead.scale(hit.reach * 0.8)), 1.4, 9);
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, pitch + (hit.reach > MeleeTuning.THRUST_REACH ? -0.15f : 0));
            return;
        }
        boolean heavy = hit.hitStop > 3;
        Fx.Way way = Fx.way(hit.way);
        Fx.slash(player, c, hit.reach, hit.way == Hit.Way.DOWN ? 0 : hit.width, way, heavy);
        if (legendary) {
            double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
            Fx.slash(level, c, player.getId(), player.position().add(0, height - 0.3, 0), ahead, hit.reach * 1.2,
                    hit.way == Hit.Way.DOWN ? 0 : hit.width, way, false, 12);
        }
        Vec3 end = player.position().add(ahead.scale(hit.reach * 0.85)).add(0, 0.9, 0);
        if (rare) Fx.burst(level, c, end, legendary ? 14 : 6, legendary ? 1.6 : 0.9, 10);
        if (hit.way == Hit.Way.DOWN) {
            Fx.crack(level, c, player.position().add(ahead.scale(1.2)), player.position().add(ahead.scale(hit.reach)), full ? 22 : 14);
            for (double d = 1.5; d <= hit.reach; d += 1.4) dig(level, player.position().add(ahead.scale(d)), full ? 14 : 6);
            if (full) Fx.ring(level, c, player.position().add(ahead.scale(hit.reach * 0.7)), 2.2, 10);
            KitFx.sound(player, full ? SoundEvents.MACE_SMASH_GROUND_HEAVY : SoundEvents.MACE_SMASH_GROUND, full ? 0.9f : 0.6f, full ? 0.8f : 1);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, pitch);
    }

    /** The colours of a weapon's swings. Those in files of their own say ({@code MeleeWeapon.palette}). */
    static Palette palette(MeleeItem weapon) {
        String id = weapon.id().getPath();
        MeleeWeapon spec = MeleeWeapons.get(id);
        if (spec != null) return spec.palette();
        return switch (id) {
            case "pointer", "git_pull", "backslash", "brute_force" -> Palette.STEEL;
            case "legacy_code" -> Palette.EARTH;
            case "force_quit" -> Palette.EMBER;
            case "ban_hammer" -> Palette.BLOOD;
            case "cron_job" -> Palette.GOLD;
            case "daisy_chain" -> Palette.STORM;
            case "singularity" -> Palette.NIGHT;
            default -> Palette.TEAL;
        };
    }

    /** A line of pixels that shoots out ahead. */
    static void thrust(ServerPlayer player, double reach) {
        Fx.thrust(player, Palette.TEAL, reach);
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
