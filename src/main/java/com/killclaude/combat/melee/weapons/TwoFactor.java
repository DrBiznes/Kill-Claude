package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.Special;
import com.killclaude.combat.melee.kit.Family;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.UncommonFx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.KitWeapon;
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Uncommon fists: every blow is confirmed, so it lands twice. The clap sends a wave ahead, and then the same wave again. */
@KitWeapon
public final class TwoFactor extends MeleeWeapon {
    public static final double REACH = 2.9, WIDTH = 1.5, JAB = 12, BOTH = 22, FIRST = 0.6, CLAP = 40, CLAP_REACH = 7, CLAP_ARC = 110;
    public static final int JAB_TICKS = 5, BOTH_TICKS = 10, ECHO = 4, CLAP_LANDS = 5, CLAP_AGAIN = 10, CLAP_STUN = 12, RECHARGE = 160;

    @Override
    public String id() {
        return "two_factor";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.FISTS;
    }

    @Override
    public boolean pair() {
        return true;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 1.45,
                Hit.thrust(REACH, WIDTH, JAB, JAB_TICKS, Move.JAB_RIGHT).push(0.12, 0.02).step(0.1),
                Hit.thrust(REACH, WIDTH, JAB, JAB_TICKS, Move.JAB_LEFT).push(0.12, 0.02).step(0.1),
                Hit.sweep(REACH + 0.3, 100, BOTH, BOTH_TICKS, Move.PUNCH_BOTH).way(Hit.Way.BOTH).push(0.6, 0.15).step(0.25).hitStop(3));
    }

    @Override
    public Special special() {
        return new Clap();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "steel gauntlets whose every blow lands a second time a moment later, and a clap whose shockwave ahead also comes twice and holds them";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, JAB, BOTH}, "more", new double[] {CLAP_REACH, CLAP, RECHARGE / 20.0});
    }

    /** A tick in a box, for the confirmation. */
    private static final PixelArt CHECK = new PixelArt(
            "..........cc",
            ".........cbe",
            "........cbe.",
            "cc.....cbe..",
            "cbc...cbe...",
            ".cbc.cbe....",
            "..cbcbe.....",
            "...cbe......",
            "....e.......");

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("check", CHECK);
    }

    @Override
    public Palette palette() {
        return Palette.TEAL;
    }

    private final class Clap implements Special {
        private int echoes;

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The blow does its first part now, and the rest a moment later. */
        @Override
        public double bladeShare() {
            return FIRST;
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            if (targets.isEmpty()) return;
            List<LivingEntity> marked = List.copyOf(targets);
            double damage = hit.damage * (1 - FIRST);
            Lingering.start(player, "two_factor_echo" + (echoes++ & 7), ECHO + 1, age -> {
                if (!holding(player, weapon)) return false;
                if (age < ECHO - 1) return true;
                for (LivingEntity target : marked) {
                    if (!KitTargeting.isValidTarget(player, target)) continue;
                    Kit.hurt(player, weapon, target, damage, 0.05, 0, 1);
                    ServerLevel level = player.serverLevel();
                    Vec3 at = target.getBoundingBox().getCenter();
                    UncommonFx.sprite(level, Palette.TEAL, Fx.art(TwoFactor.this, "check"), at.add(0, target.getBbHeight() * 0.6, 0), 0.32, 0.45, 8);
                    UncommonFx.burst(level, Palette.TEAL, at, 6, 0.7, 7);
                }
                KitFx.sound(player, SoundEvents.NOTE_BLOCK_PLING.value(), 0.5f, 1.8f);
                return false;
            });
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            ServerLevel level = player.serverLevel();
            if (use.age == 0) {
                MeleeItem.show(player, Move.PUNCH_BOTH, 0.8, Vec3.ZERO, 0);
                // Two phantom hands, one from each side, that meet ahead.
                Vec3 ahead = use.way, side = new Vec3(-ahead.z, 0, ahead.x), middle = player.position().add(ahead.scale(3.8)).add(0, -0.15, 0);
                for (int s = -1; s <= 1; s += 2) {
                    UncommonFx.hand(level, Palette.TEAL, middle.add(side.scale(2.6 * s)), middle.add(side.scale(0.3 * s)), 1.5, side.scale(-s), Fx.Reach.UP, s < 0, 0, 0, false, true, false, CLAP_LANDS + 1);
                    UncommonFx.hand(level, Palette.TEAL, middle.add(side.scale(0.3 * s)), middle.add(side.scale(0.3 * s)), 1.5, side.scale(-s), Fx.Reach.UP, s < 0, 0, 0, false, true, true, 9);
                }
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.8f);
                return true;
            }
            if (use.age == CLAP_LANDS) {
                Vec3 origin = player.position(), ahead = use.way;
                wave(player, weapon, origin, ahead);
                Lingering.start(player, "two_factor_clap", CLAP_AGAIN + 1, age -> {
                    if (!holding(player, weapon)) return false;
                    if (age < CLAP_AGAIN - 1) return true;
                    wave(player, weapon, origin, ahead);
                    return false;
                });
                return false;
            }
            return true;
        }

        private void wave(ServerPlayer player, MeleeItem weapon, Vec3 origin, Vec3 ahead) {
            ServerLevel level = player.serverLevel();
            Vec3 middle = origin.add(ahead.scale(3.6)).add(0, 1.2, 0);
            UncommonFx.burst(level, Palette.TEAL, middle, 26, 2.4, 11);
            for (int i = 1; i <= 3; i++) {
                double r = CLAP_REACH * i / 3;
                UncommonFx.slash(level, Palette.TEAL, -1, origin.add(0, 0.5, 0), ahead, r, CLAP_ARC, Fx.Way.FROM_RIGHT, false, 6 + i * 2);
            }
            // Where the wave is, not where its maker has got to or looks by now.
            for (LivingEntity target : Kit.around(player, origin, CLAP_REACH)) {
                Vec3 to = target.position().subtract(origin).multiply(1, 0, 1);
                if (to.length() > target.getBbWidth() / 2 + 0.8 && to.normalize().dot(ahead) < Math.cos(Math.toRadians(CLAP_ARC / 2 + 5))) continue;
                Kit.hurt(player, weapon, target, CLAP, 0.3, 0.1, 3);
                Kit.stun(player, target, CLAP_STUN);
                UncommonFx.sprite(level, Palette.TEAL, Fx.art(TwoFactor.this, "check"), target.getBoundingBox().getCenter().add(0, target.getBbHeight() * 0.6, 0), 0.4, 0.5, 9);
            }
            KitFx.sound(level, middle, SoundEvents.MACE_SMASH_AIR, 1f, 1.3f);
        }

        private boolean holding(ServerPlayer player, MeleeItem weapon) {
            ItemStack held = player.getMainHandItem();
            return held.getItem() == weapon;
        }
    }
}
