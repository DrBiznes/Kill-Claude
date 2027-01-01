package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.melee.kit.LegendaryFx;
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
import com.killclaude.combat.melee.kit.Lingering;
import com.killclaude.combat.melee.kit.MeleeWeapon;
import com.killclaude.combat.melee.kit.Palette;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.meta.unlock.Deed;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Legendary fists. Every punch is thrown again by a phantom hand, and RMB raises two of them as tall as a house: they drag the arena together,
 * clap, lift, and come down as fists.
 */
@KitWeapon
public final class GodObject extends MeleeWeapon {
    public static final double REACH = 3.2, WIDTH = 1.6, PUNCH = 22, BOTH = 33, BLADE = 0.7, SPLASH = 2.5,
            AHEAD = 13, FIELD = 13, CLAP = 70, CRUSH = 110, CRUSH_RADIUS = 8, APART = 10, HEIGHT = 11;
    /** Where the fists come down: so far to either side, from so high, the wrist ending so much of a hand above the floor. */
    private static final double SLAMMED = 4.6, HIGH = 12, WRIST = 0.68;
    public static final int PUNCH_TICKS = 6, BOTH_TICKS = 12, PHANTOM = 5, RECHARGE = 360;
    /** When the hands are up, when they meet, when they are high above, and when they land, in ticks after the press. */
    public static final int RISEN = 16, CLAPPED = 34, LIFTED = 52, CRUSHED = 62, GONE = 90;

    @Override
    public String id() {
        return "god_object";
    }

    @Override
    public Tier tier() {
        return Tier.LEGENDARY;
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
        return Palette.GOLD;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.HAMMER, 0.9,
                Hit.thrust(REACH, WIDTH, PUNCH, PUNCH_TICKS, Move.JAB_RIGHT).push(0.2, 0.05).step(0.1).hitStop(3),
                Hit.thrust(REACH, WIDTH, PUNCH, PUNCH_TICKS, Move.JAB_LEFT).push(0.2, 0.05).step(0.1).hitStop(3),
                Hit.sweep(REACH + 0.8, 130, BOTH, BOTH_TICKS, Move.PUNCH_BOTH).way(Hit.Way.BOTH).push(0.9, 0.3).step(0.25).hitStop(5));
    }

    @Override
    public Special special() {
        return new Hands();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "divine gauntlets: phantom hands punch along, and its skill raises two hands as tall as a house that drag a whole arena together, clap and crush it";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, PUNCH, BOTH},
                "more", new double[] {SPLASH},
                "big", new double[] {FIELD, CLAP, CRUSH, CRUSH_RADIUS, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.GOLD, 5f, Motes.RISE, 12, new float[] {8, 4, 8}, new float[] {8, 14, 8}, new float[] {8, 27, 8});
    }

    @Override
    public Earn earn() {
        return new Earn(Deed.CROWD, 10);
    }

    private final class Hands implements Special {
        private int echoes;
        private boolean left;

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public double bladeShare() {
            return BLADE;
        }

        /** A phantom hand throws the same punch again, and it hurts whoever stands close by as well. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            ServerLevel level = player.serverLevel();
            Vec3 ahead = KitTargeting.horizontalLook(player), side = new Vec3(-ahead.z, 0, ahead.x);
            boolean both = hit.damage == BOTH;
            Vec3 eye = player.position().add(0, 0.65, 0);
            if (both) {
                Vec3 middle = eye.add(ahead.scale(4.4)).add(0, -0.7, 0);
                for (int s = -1; s <= 1; s += 2) {
                    LegendaryFx.hand(level, Palette.GOLD, middle.add(side.scale(3.6 * s)), middle.add(side.scale(0.9 * s)), 3.2, side.scale(-s), Fx.Reach.UP, s < 0, 0, 0, false, true, false, PHANTOM);
                    LegendaryFx.hand(level, Palette.GOLD, middle.add(side.scale(0.9 * s)), middle.add(side.scale(0.9 * s)), 3.2, side.scale(-s), Fx.Reach.UP, s < 0, 0, 0, false, true, true, 8);
                }
            } else {
                left = !left;
                double s = left ? 1 : -1;
                Vec3 from = eye.add(side.scale(1.9 * s)).add(ahead.scale(-0.2)), to = eye.add(side.scale(0.9 * s)).add(ahead.scale(2.6));
                LegendaryFx.hand(level, Palette.GOLD, from, to, 1.9, ahead, Fx.Reach.FORWARD, left, 3, 3, false, true, true, PHANTOM + 2);
            }
            if (targets.isEmpty()) return;
            Set<LivingEntity> near = new LinkedHashSet<>(targets);
            for (LivingEntity target : targets) near.addAll(Kit.around(player, target.position(), SPLASH));
            double damage = hit.damage * (1 - BLADE);
            Lingering.start(player, "god_object_echo" + (echoes++ & 7), PHANTOM + 1, age -> {
                if (player.getMainHandItem().getItem() != weapon) return false;
                if (age < PHANTOM - 1) return true;
                for (LivingEntity target : near) {
                    if (!KitTargeting.isValidTarget(player, target)) continue;
                    Kit.hurt(player, weapon, target, damage, 0.2, 0.05, 2);
                    LegendaryFx.burst(level, Palette.GOLD, target.getBoundingBox().getCenter(), 9, 1.2, 9);
                }
                if (both) LegendaryFx.ring(level, Palette.GOLD, player.position().add(ahead.scale(4.4)), 3, 9);
                KitFx.sound(player, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6f, 0.6f);
                return false;
            });
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            MeleeItem.show(player, Move.PUNCH_BOTH, 0.7, Vec3.ZERO, 0);
            Vec3 ahead = KitTargeting.horizontalLook(player);
            raise(player, weapon, field(player, ahead), ahead);
            return false;
        }

        /** The floor so far ahead, level whatever the player looks at, or just short of a wall. */
        private Vec3 field(ServerPlayer player, Vec3 ahead) {
            Vec3 eye = player.getEyePosition();
            var hit = player.level().clip(new ClipContext(eye, eye.add(ahead.scale(AHEAD)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            return Kit.ground(player, hit.getType() == HitResult.Type.MISS ? hit.getLocation() : hit.getLocation().subtract(ahead));
        }

        private void raise(ServerPlayer player, MeleeItem weapon, Vec3 middle, Vec3 ahead) {
            ServerLevel level = player.serverLevel();
            Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
            LegendaryFx.gloom(level, Palette.GOLD, player.position(), 30, GONE);
            LegendaryFx.storm(level, Palette.GOLD, middle, FIELD, GONE - 16);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 foot = middle.add(side.scale(APART * s));
                hand(level, foot.add(0, -HEIGHT, 0), foot, palm(side, ahead, s), Fx.Reach.UP, s < 0, 0, 0, true, false, false, RISEN);
                LegendaryFx.ring(level, Palette.GOLD, foot, 4, RISEN);
                LegendaryFx.burst(level, Palette.GOLD, foot.add(0, 0.4, 0), 40, 4, RISEN + 6);
                for (int i = -2; i <= 2; i++) LegendaryFx.crack(level, Palette.GOLD, foot, foot.add(ahead.scale(i * 2.2)).add(side.scale(-s * (3 - Math.abs(i)))), CRUSHED);
            }
            KitFx.sound(level, middle, SoundEvents.WARDEN_EMERGE, 1.4f, 1.3f);
            Lingering.start(player, "god_object_hands", GONE, age -> {
                if (player.getMainHandItem().getItem() != weapon) return false;
                if (age == RISEN) {
                    // Wound back a little, then in.
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 foot = middle.add(side.scale(APART * s)), met = middle.add(side.scale(2.9 * s));
                        hand(level, foot, met, palm(side, ahead, s), Fx.Reach.UP, s < 0, 0, 0, false, true, false, CLAPPED - RISEN);
                    }
                    KitFx.sound(level, middle, SoundEvents.MACE_SMASH_AIR, 1.4f, 0.5f);
                }
                if (age > RISEN && age < CLAPPED) {
                    for (LivingEntity target : Kit.around(player, middle, FIELD)) Kit.pull(target, middle, 0.75);
                }
                if (age == CLAPPED) {
                    clap(player, weapon, middle, ahead);
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 met = middle.add(side.scale(2.9 * s));
                        hand(level, met, met, palm(side, ahead, s), Fx.Reach.UP, s < 0, 0, 0, false, true, false, 8);
                    }
                }
                if (age == CLAPPED + 8) {
                    // They draw apart, close into fists and hang high above.
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 from = middle.add(side.scale(2.9 * s)), high = middle.add(side.scale(SLAMMED * s)).add(0, HIGH, 0);
                        hand(level, from, high, palm(side, ahead, s), Fx.Reach.UP, s < 0, 0, 3, false, true, false, LIFTED - CLAPPED - 8);
                    }
                }
                if (age == LIFTED) {
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 high = middle.add(side.scale(SLAMMED * s)).add(0, HIGH, 0), down = middle.add(side.scale(SLAMMED * s)).add(0, HEIGHT * WRIST, 0);
                        hand(level, high, down, ahead.scale(-1), Fx.Reach.DOWN, s < 0, 3, 3, false, false, false, CRUSHED - LIFTED);
                    }
                    KitFx.sound(level, middle, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.2f, 0.5f);
                }
                if (age == CRUSHED) {
                    crush(player, weapon, middle);
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 down = middle.add(side.scale(SLAMMED * s)).add(0, HEIGHT * WRIST, 0);
                        hand(level, down, down, ahead.scale(-1), Fx.Reach.DOWN, s < 0, 3, 3, false, false, false, 14);
                    }
                }
                if (age == CRUSHED + 14) {
                    for (int s = -1; s <= 1; s += 2) {
                        Vec3 down = middle.add(side.scale(SLAMMED * s)).add(0, HEIGHT * WRIST, 0);
                        hand(level, down, down.add(0, -HEIGHT, 0), ahead.scale(-1), Fx.Reach.DOWN, s < 0, 3, 3, true, true, true, 12);
                    }
                }
                return true;
            });
        }

        private static Vec3 palm(Vec3 side, Vec3 ahead, int s) {
            return side.scale(-s).add(ahead.scale(-0.8)).normalize();
        }

        private void hand(ServerLevel level, Vec3 from, Vec3 to, Vec3 facing, Fx.Reach reach, boolean isLeft, int curlFrom, int curlTo,
                          boolean clip, boolean ghost, boolean fade, int ticks) {
            // A tick longer, so that the next one is there before this one is gone.
            LegendaryFx.hand(level, Palette.GOLD, from, to, HEIGHT, facing, reach, isLeft, curlFrom, curlTo, clip, ghost, fade, ticks + 1);
        }

        private void clap(ServerPlayer player, MeleeItem weapon, Vec3 middle, Vec3 ahead) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : Kit.around(player, middle, FIELD)) {
                Kit.hurt(player, weapon, target, CLAP, 0, 0.25, 6);
                Kit.stun(player, target, 30);
                LegendaryFx.burst(level, Palette.GOLD, target.getBoundingBox().getCenter(), 14, 1.6, 12);
            }
            Vec3 up = middle.add(0, 5, 0);
            LegendaryFx.beam(level, Palette.GOLD, middle.add(ahead.scale(-FIELD * 0.5)).add(0, 0.3, 0), middle.add(ahead.scale(FIELD * 0.8)).add(0, 0.3, 0), 0.5, 10);
            LegendaryFx.pillar(level, Palette.GOLD, middle, 1.1, 18, 14);
            for (int i = 1; i <= 3; i++) LegendaryFx.ring(level, Palette.GOLD, middle, FIELD * i / 3, 8 + i * 4);
            LegendaryFx.burst(level, Palette.GOLD, up, 90, 9, 22);
            KitFx.sound(level, middle, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.6f);
            KitFx.sound(level, middle, SoundEvents.BELL_RESONATE, 1.5f, 0.6f);
        }

        private void crush(ServerPlayer player, MeleeItem weapon, Vec3 middle) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : Kit.around(player, middle, CRUSH_RADIUS)) {
                Kit.hurt(player, weapon, target, CRUSH, 0.6, 0.6, 8);
                Kit.launch(target, 0.9);
            }
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + 0.2;
                Vec3 end = middle.add(Math.cos(a) * FIELD, 0, Math.sin(a) * FIELD);
                LegendaryFx.crack(level, Palette.GOLD, middle, end, 34);
                LegendaryFx.spikes(level, Palette.GOLD, middle.lerp(end, 0.3), middle.lerp(end, 0.75), i % 2 == 0 ? 2.2 : 1.4, 5, 20);
            }
            LegendaryFx.ring(level, Palette.GOLD, middle, CRUSH_RADIUS, 10);
            LegendaryFx.ring(level, Palette.GOLD, middle, FIELD, 18);
            LegendaryFx.burst(level, Palette.GOLD, middle.add(0, 1, 0), 100, 10, 24);
            for (int i = 0; i < 5; i++) LegendaryFx.bolt(level, Palette.GOLD, middle.add(Math.cos(i * 1.26) * 6, 16, Math.sin(i * 1.26) * 6), middle.add(Math.cos(i * 1.26) * 2, 0, Math.sin(i * 1.26) * 2), 0.3, 10);
            KitFx.sound(level, middle, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.5f);
            KitFx.sound(level, middle, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 0.5f);
        }
    }
}
