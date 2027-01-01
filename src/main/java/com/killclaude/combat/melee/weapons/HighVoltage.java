package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.melee.Chain;
import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Move;
import com.killclaude.combat.melee.Special;
import com.killclaude.combat.melee.kit.Family;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Kit;
import com.killclaude.combat.melee.kit.KitWeapon;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.RareFx;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Rare fists: every blow shocks, the finisher's lightning leaps on, and the slam brings the thunder down on a whole pack. */
@KitWeapon
public final class HighVoltage extends MeleeWeapon {
    public static final double REACH = 2.9, WIDTH = 1.5, JAB = 16, SMASH = 22, ARC_DAMAGE = 14, ARC_REACH = 6,
            SLAM = 70, SLAM_RADIUS = 5, LEAP_DAMAGE = 36, LEAP_REACH = 9;
    public static final int JAB_TICKS = 6, SMASH_TICKS = 8, ARCS = 3, LEAPS = 8, SHOCK_TICKS = 80, SLAM_LANDS = 7, SLAM_STUN = 14, RECHARGE = 220;

    @Override
    public String id() {
        return "high_voltage";
    }

    @Override
    public Tier tier() {
        return Tier.RARE;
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
    public Palette palette() {
        return Palette.STORM;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 1.25,
                Hit.thrust(REACH, WIDTH, JAB, JAB_TICKS, Move.JAB_RIGHT).push(0.15, 0.02).step(0.1),
                Hit.thrust(REACH, WIDTH, JAB, JAB_TICKS, Move.JAB_LEFT).push(0.15, 0.02).step(0.1),
                Hit.thrust(REACH + 0.5, WIDTH, SMASH, SMASH_TICKS, Move.JAB_RIGHT).push(0.7, 0.2).step(0.25).hitStop(4));
    }

    @Override
    public Special special() {
        return new Thunder();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.EFFECT);
    }

    @Override
    public String fact() {
        return "electric gauntlets: every blow shocks, the third one arcs on to others, and a ground slam throws chain lightning through a whole pack";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, JAB, SMASH},
                "more", new double[] {ARCS, ARC_DAMAGE, SLAM, SLAM_RADIUS, LEAPS, LEAP_DAMAGE, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.STORM, 4.5f, Motes.RISE, 10, new float[] {8, 3, 8}, new float[] {8, 11, 8}, new float[] {8, 22, 8});
    }

    private static final class Thunder implements Special {
        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : targets) {
                Statuses.hold(player, target, Status.SHOCK, SHOCK_TICKS, 1);
                Vec3 at = target.getBoundingBox().getCenter();
                RareFx.bolt(level, Palette.STORM, at.add((level.random.nextDouble() - 0.5) * 1.4, 0.9, (level.random.nextDouble() - 0.5) * 1.4), at, 0.05, 5);
            }
            if (hit.damage != SMASH || targets.isEmpty()) return;
            LivingEntity from = targets.getFirst();
            Vec3 middle = from.getBoundingBox().getCenter();
            nearest(player, from.position(), ARC_REACH, targets).stream().limit(ARCS).forEach(other -> {
                RareFx.bolt(level, Palette.STORM, middle, other.getBoundingBox().getCenter(), 0.09, 8);
                RareFx.burst(level, Palette.STORM, other.getBoundingBox().getCenter(), 8, 0.8, 8);
                Statuses.hold(player, other, Status.SHOCK, SHOCK_TICKS, 1);
                Kit.hurt(player, weapon, other, ARC_DAMAGE, 0.1, 0, 2);
            });
            KitFx.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.25f, 1.9f);
        }

        private static List<LivingEntity> nearest(ServerPlayer player, Vec3 at, double reach, List<LivingEntity> but) {
            List<LivingEntity> out = new ArrayList<>(Kit.around(player, at, reach));
            out.removeAll(but);
            out.sort(Comparator.comparingDouble(e -> e.position().distanceToSqr(at)));
            return out;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            ServerLevel level = player.serverLevel();
            if (use.age == 0) {
                MeleeItem.show(player, Move.PUNCH_BOTH, 0.9, Vec3.ZERO, 0);
                RareFx.orbit(player, Palette.STORM, 0.9, 1.1, 5, SLAM_LANDS + 3);
                KitFx.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.5f, 1.6f);
                return true;
            }
            if (use.age < SLAM_LANDS) return true;
            Vec3 ground = Kit.ground(player, player.position().add(use.way.scale(3.2)));
            // The sky answers where the fists land.
            // From high on either side, so the way ahead stays clear to see.
            Vec3 side = new Vec3(-use.way.z, 0, use.way.x);
            for (int i = -1; i <= 1; i += 2) {
                RareFx.bolt(level, Palette.STORM, ground.add(side.scale(i * 8)).add(0, 12, 0), ground.add(side.scale(i * 2.5)), 0.11, 10);
                RareFx.bolt(level, Palette.STORM, ground.add(side.scale(i * 4)).add(0, 9, 0), ground.add(side.scale(i * SLAM_RADIUS * 0.8)), 0.07, 8);
            }
            RareFx.ring(level, Palette.STORM, ground, SLAM_RADIUS, 10);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 + 0.3;
                Vec3 end = ground.add(Math.cos(a) * SLAM_RADIUS, 0, Math.sin(a) * SLAM_RADIUS);
                RareFx.crack(level, Palette.STORM, ground, end, 24);
                RareFx.spikes(level, Palette.STORM, ground.lerp(end, 0.7), end, 0.9, 2, 14);
            }
            RareFx.burst(level, Palette.STORM, ground.add(0, 0.3, 0), 30, 3.5, 14);
            List<LivingEntity> struck = Kit.around(player, ground, SLAM_RADIUS);
            for (LivingEntity target : struck) {
                shocked(player, weapon, target, SLAM);
                Kit.launch(target, 0.55);
                Kit.stun(player, target, SLAM_STUN);
            }
            // From whoever was struck (or the place itself) it leaps to the nearest not yet hit, over and over.
            Vec3 at = struck.isEmpty() ? ground.add(0, 1, 0) : struck.getFirst().getBoundingBox().getCenter();
            List<LivingEntity> done = new ArrayList<>(struck);
            for (int i = 0; i < LEAPS; i++) {
                List<LivingEntity> near = nearest(player, at.add(0, -1, 0), LEAP_REACH, done);
                if (near.isEmpty()) break;
                LivingEntity next = near.getFirst();
                Vec3 to = next.getBoundingBox().getCenter();
                RareFx.bolt(level, Palette.STORM, at, to, 0.14, 12);
                RareFx.bolt(level, Palette.STORM, to.add(0, 9, 0), to, 0.07, 10);
                RareFx.ring(level, Palette.STORM, next.position(), 1.3, 9);
                RareFx.orbit(next, Palette.STORM, next.getBbWidth() * 0.7 + 0.2, next.getBbHeight() * 0.6, 3, 20);
                shocked(player, weapon, next, LEAP_DAMAGE);
                done.add(next);
                at = to;
            }
            KitFx.sound(level, ground, SoundEvents.LIGHTNING_BOLT_THUNDER, 1f, 1.1f);
            KitFx.sound(level, ground, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1f, 0.8f);
            return false;
        }

        private static void shocked(ServerPlayer player, MeleeItem weapon, LivingEntity target, double damage) {
            Statuses.hold(player, target, Status.SHOCK, SHOCK_TICKS, 1);
            Kit.hurt(player, weapon, target, damage, 0.2, 0.1, 5);
        }
    }
}
