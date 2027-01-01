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
 * Legendary polearm: a living greatstaff. Roots break out under whoever its swings strike. Its skill grows a tree as tall as the sky over
 * the arena: its roots crawl to every enemy and run them through, and at the end its whole crown comes down.
 */
@KitWeapon
public final class MainBranch extends MeleeWeapon {
    public static final double REACH = 4.3, ARC = 150, SWEEP = 30, ROUND = 48, BLADE = 0.8, SPLASH = 2.0;
    public static final int SWEEP_TICKS = 10, ROUND_TICKS = 14, SPROUT = 5;
    public static final double RADIUS = 22, ROOTS = 25, FALL = 70;
    public static final int WAVES = 3, FIRST = 28, BETWEEN = 24, GROWS = 9, CROWN = 108, DURATION = 140, RECHARGE = 400;
    /** How great the tree is, where there is sky for it, and how far off it grows. */
    private static final double HEIGHT = 16, SPREAD = 12, AHEAD = 25, ASIDE = 10;

    @Override
    public String id() {
        return "main_branch";
    }

    @Override
    public Tier tier() {
        return Tier.LEGENDARY;
    }

    @Override
    public Family family() {
        return Family.POLEARMS;
    }

    @Override
    public Palette palette() {
        return Palette.VENOM;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.POLE, 0.8,
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.POLE_RIGHT).way(Hit.Way.FROM_RIGHT).push(0.35, 0.1).hitStop(3),
                Hit.sweep(REACH, ARC, SWEEP, SWEEP_TICKS, Move.POLE_LEFT).way(Hit.Way.FROM_LEFT).push(0.35, 0.1).hitStop(3),
                Hit.sweep(REACH + 0.4, 300, ROUND, ROUND_TICKS, Move.POLE_ROUND).push(0.8, 0.25).hitStop(5));
    }

    /** Its own swing: two deep green blades with leaves off them, in place of the pale bands. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player);
        Fx.Way way = Fx.way(hit.way);
        double height = player.getBbHeight() * 0.55;
        LegendaryFx.slash(player, Palette.LEAF, hit.reach, hit.width, way, true);
        LegendaryFx.slash(level, Palette.LEAF, player.getId(), player.position().add(0, height - 0.45, 0), ahead, hit.reach * 1.15, hit.width, way, false, 12);
        LegendaryFx.leaves(level, Palette.LEAF, player.position().add(ahead.scale(hit.reach)), 2.5, 2.2, 26, 14);
        LegendaryFx.burst(level, Palette.EARTH, player.position().add(ahead.scale(hit.reach * 0.85)).add(0, 0.9, 0), 10, 1.4, 10);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, 0.8f);
        return true;
    }

    @Override
    public Special special() {
        return new Tree();
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a living greatstaff whose swings make roots break out under enemies, and which grows a giant tree whose roots spike every enemy in the arena and whose crown then falls on them";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, SWEEP, ROUND},
                "more", new double[] {SPLASH},
                "big", new double[] {RADIUS, WAVES, ROOTS, FALL, RECHARGE / 20.0});
    }

    @Override
    public Aura aura() {
        return new Aura(Palette.VENOM, 5f, Motes.RISE, 14, new float[] {8, 10, 8}, new float[] {8, 20, 8}, new float[] {8, 31, 8});
    }

    @Override
    public Earn earn() {
        return new Earn(Deed.BRANCHES, 10);
    }

    private static final class Tree implements Special {
        private int sprouts;

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public double bladeShare() {
            return BLADE;
        }

        /** Leaves fly after the swing, and a moment later roots break out under whoever it struck and whoever stands by them. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            ServerLevel level = player.serverLevel();
            Vec3 ahead = KitTargeting.horizontalLook(player), side = new Vec3(-ahead.z, 0, ahead.x);
            boolean round = hit.damage == ROUND;
            double off = round ? 0 : hit.way == Hit.Way.FROM_LEFT ? 1.6 : -1.6;
            LegendaryFx.leaves(level, Palette.VENOM, player.position().add(ahead.scale(2.8)).add(side.scale(off)), round ? 4 : 2, 2.4, round ? 40 : 14, 12);
            if (targets.isEmpty()) return;
            Set<LivingEntity> near = new LinkedHashSet<>(targets);
            for (LivingEntity target : targets) near.addAll(Kit.around(player, target.position(), SPLASH));
            double damage = hit.damage * (1 - BLADE);
            // Straight out of the floor under them: nothing crawls through the view.
            for (LivingEntity target : near) LegendaryFx.root(level, Palette.VENOM, target.position(), target.position(), round ? 1.5 : 1.0, SPROUT, 15);
            Lingering.start(player, "main_branch_sprout" + (sprouts++ & 7), SPROUT + 1, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age < SPROUT - 1) return true;
                for (LivingEntity target : near) {
                    if (!KitTargeting.isValidTarget(player, target)) continue;
                    Kit.hurt(player, weapon, target, damage, 0, 0.08, 1);
                    LegendaryFx.burst(level, Palette.VENOM, target.getBoundingBox().getCenter(), 8, 1.1, 10);
                }
                KitFx.sound(player, SoundEvents.ROOTS_BREAK, 1.3f, 0.7f);
                return false;
            });
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            MeleeItem.show(player, Move.POLE_ROUND, 0.8, Vec3.ZERO, 0);
            ServerLevel level = player.serverLevel();
            Vec3 middle = player.position(), ahead = KitTargeting.horizontalLook(player);
            Vec3 foot = seat(player, ahead);
            double height = sky(player, foot);
            double spread = SPREAD * Math.max(0.55, height / HEIGHT);
            LegendaryFx.root(level, Palette.VENOM, middle.add(ahead.scale(5)), foot, 2.5, 14, 30);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                LegendaryFx.crack(level, Palette.VENOM, foot, foot.add(Math.cos(a) * 7, 0, Math.sin(a) * 7), 40);
            }
            LegendaryFx.burst(level, Palette.EARTH, foot.add(0, 0.5, 0), 60, 6, 24);
            LegendaryFx.ring(level, Palette.VENOM, foot, 8, 18);
            LegendaryFx.ring(level, Palette.VENOM, middle, RADIUS, 24);
            KitFx.sound(level, foot, SoundEvents.WARDEN_EMERGE, 1.6f, 1.2f);
            KitFx.sound(player, SoundEvents.AZALEA_LEAVES_BREAK, 2f, 0.6f);
            Lingering.start(player, "main_branch", DURATION, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                if (age % 3 == 0 && age < DURATION - 2) {
                    LegendaryFx.tree(level, Palette.VENOM, foot, height, spread, age, DURATION, 5);
                    if (age > 30) LegendaryFx.leaves(level, Palette.VENOM, middle, RADIUS * 0.8, Math.max(5, height * 0.7), 150, 5);
                }
                if (age % 8 == 0 && age < DURATION - 16) LegendaryFx.gloom(level, Palette.VENOM, middle, RADIUS, 22);
                if (age == 22) KitFx.sound(level, foot, SoundEvents.CHERRY_WOOD_PLACE, 2f, 0.5f);
                int wave = (age - FIRST) / BETWEEN;
                if (age >= FIRST && wave < WAVES) {
                    if ((age - FIRST) % BETWEEN == 0) reach(player, middle, foot);
                    if ((age - FIRST) % BETWEEN == GROWS) impale(player, weapon, middle);
                }
                if (age == CROWN - 10) gather(player, middle, height);
                if (age == CROWN) fall(player, weapon, middle);
                return true;
            });
            return false;
        }

        /** Far ahead and to one side, so that it never stands where one looks: the left if there is room, else the right. */
        private Vec3 seat(ServerPlayer player, Vec3 ahead) {
            Vec3 left = new Vec3(ahead.z, 0, -ahead.x), eye = player.getEyePosition();
            // Looked for from above whatever one can duck behind: a tree this tall stands well past a low wall or a pillar's foot.
            Vec3 from = eye.add(0, 3, 0);
            if (player.level().clip(new ClipContext(eye, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) from = eye;
            Vec3 best = null;
            double room = -1;
            for (int side = 1; side >= -1; side -= 2) {
                Vec3 want = from.add(ahead.scale(AHEAD)).add(left.scale(ASIDE * side));
                var hit = player.level().clip(new ClipContext(from, want, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                // Two blocks short of what is in the way, and never back past where one looks from.
                Vec3 at = hit.getType() == HitResult.Type.MISS ? want : from.add(want.subtract(from).normalize().scale(Math.max(0, hit.getLocation().distanceTo(from) - 2)));
                if (best == null || at.distanceTo(from) > room + 3) {
                    room = at.distanceTo(from);
                    best = at;
                }
            }
            return Kit.ground(player, best);
        }

        /** As tall as there is room for under whatever is overhead. */
        private double sky(ServerPlayer player, Vec3 foot) {
            Vec3 from = foot.add(0, 1.5, 0);
            var hit = player.level().clip(new ClipContext(from, from.add(0, HEIGHT, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            return hit.getType() == HitResult.Type.MISS ? HEIGHT : Math.max(8, hit.getLocation().y - foot.y - 1);
        }

        /** Its roots set out for everybody. */
        private void reach(ServerPlayer player, Vec3 middle, Vec3 foot) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : Kit.around(player, middle, RADIUS)) LegendaryFx.root(level, Palette.VENOM, foot, target.position(), 2.6, GROWS, GROWS + 14);
            KitFx.sound(level, foot, SoundEvents.ROOTED_DIRT_BREAK, 2f, 0.5f);
        }

        private void impale(ServerPlayer player, MeleeItem weapon, Vec3 middle) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : Kit.around(player, middle, RADIUS)) {
                Kit.hurt(player, weapon, target, ROOTS, 0, 0.35, 4);
                Kit.stun(player, target, 15);
                LegendaryFx.burst(level, Palette.VENOM, target.getBoundingBox().getCenter(), 14, 1.6, 14);
                LegendaryFx.burst(level, Palette.EARTH, target.position().add(0, 0.2, 0), 10, 1.2, 12);
                KitFx.sound(level, target.position(), SoundEvents.ROOTS_BREAK, 1.2f, 0.6f);
            }
        }

        /** The crown lets go: boughs of light come down to every enemy, which lands a moment later. */
        private void gather(ServerPlayer player, Vec3 middle, double height) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : Kit.around(player, middle, RADIUS)) {
                Vec3 at = target.position();
                LegendaryFx.fly(level, Palette.VENOM, at.add(0, Math.max(6, height * 0.75), 0), at.add(0, 0.8, 0), 0.6, 10, "");
            }
            LegendaryFx.storm(level, Palette.VENOM, middle, RADIUS, 36);
            KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_3.value(), 1.2f, 0.6f);
        }

        private void fall(ServerPlayer player, MeleeItem weapon, Vec3 middle) {
            ServerLevel level = player.serverLevel();
            for (LivingEntity target : Kit.around(player, middle, RADIUS)) {
                Kit.hurt(player, weapon, target, FALL, 0.3, 0.5, 8);
                Vec3 at = target.position();
                // Close by, it is leaves and a ring; only far off does a column of light stand, so that the view stays open.
                boolean far = at.distanceToSqr(player.position()) > 64;
                if (far) LegendaryFx.pillar(level, Palette.VENOM, at, 0.5, 11, 14);
                LegendaryFx.ring(level, Palette.VENOM, at, far ? 3 : 1.6, 12);
                LegendaryFx.leaves(level, Palette.VENOM, at, far ? 2.5 : 1.5, 3.5, far ? 40 : 18, 22);
                LegendaryFx.burst(level, Palette.VENOM, at.add(0, 1, 0), far ? 30 : 12, far ? 3.5 : 1.4, 18);
            }
            // The whole crown in the air, high and wide: no rings here, which would lie as a band across the view.
            LegendaryFx.leaves(level, Palette.LEAF, middle, RADIUS * 0.7, 8, 320, 40);
            KitFx.sound(player, SoundEvents.GENERIC_EXPLODE.value(), 1.1f, 0.6f);
            KitFx.sound(player, SoundEvents.AZALEA_LEAVES_BREAK, 2f, 0.5f);
            KitFx.sound(player, SoundEvents.BELL_RESONATE, 1.2f, 0.7f);
        }
    }
}
