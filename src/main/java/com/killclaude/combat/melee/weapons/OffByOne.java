package com.killclaude.combat.melee.weapons;

import com.killclaude.combat.DamageEvent;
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
import com.killclaude.combat.melee.kit.PixelArt;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/** Uncommon dagger, a pair: the last cut of the chain is counted once more, and a thrown knife that runs one past the end. */
@KitWeapon
public final class OffByOne extends MeleeWeapon {
    public static final double REACH = 3.0, ARC = 100, CROSS_REACH = 3.2, CROSS_ARC = 120;
    public static final double CUT = 11, CROSS = 18, AGAIN = 5;
    public static final int CUT_TICKS = 5, CROSS_TICKS = 9, AGAIN_AFTER = 5;
    public static final double THROW = 12, DAMAGE = 22, PAST = 4, KNIFE = 0.8;
    public static final int OUT = 8, BACK = 8, ON = 3, RECHARGE = 140;

    @Override
    public String id() {
        return "off_by_one";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.DAGGERS;
    }

    @Override
    public boolean twin() {
        return true;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.CUT, 1.85,
                cut(Move.DAGGER_RIGHT, Hit.Way.FROM_RIGHT), cut(Move.DAGGER_LEFT, Hit.Way.FROM_LEFT), cut(Move.DAGGER_RIGHT, Hit.Way.FROM_RIGHT),
                Hit.sweep(CROSS_REACH, CROSS_ARC, CROSS, CROSS_TICKS, Move.DAGGER_BOTH).way(Hit.Way.BOTH).push(0.4, 0.1).step(0.2).hitStop(3));
    }

    private static Hit cut(Move move, Hit.Way way) {
        return Hit.sweep(REACH, ARC, CUT, CUT_TICKS, move).way(way).push(0.15, 0.02).step(0.12);
    }

    @Override
    public Special special() {
        return new Loop(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a pair of quick knives whose fourth cut strikes twice, and can throw one that cuts on the way out, on the way back and once past the thrower";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {3, CUT, CROSS, AGAIN}, "more", new double[] {THROW, DAMAGE, PAST, RECHARGE / 20.0});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of(
                "knife", new PixelArt("..w..", ".wcb.", ".wcbe", ".wbbe", ".wbbe", ".wbee", "wcbbee", "kkkkk", ".kek.", ".kek.", ".kkk.", ".ccc."),
                "one", new PixelArt(
                        "..........kkk.",
                        "...kkk...kkck.",
                        "...kck..kccck.",
                        ".kkkckkk.kkck.",
                        ".kcccccck.kck.",
                        ".kkkckkk..kck.",
                        "...kck..kkkckk",
                        "...kkk..kcccck",
                        "........kkkkkk"));
    }

    private static boolean holds(ServerPlayer player, MeleeItem weapon) {
        return player.getMainHandItem().is(weapon);
    }

    /** Where the throwing hand is. */
    private static Vec3 hand(ServerPlayer player) {
        return player.position().add(0, player.getEyeHeight() - 0.4, 0);
    }

    private static final class Loop implements Special {
        private final MeleeWeapon me;

        Loop(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        /** The fourth cut is counted once more. */
        @Override
        public void landed(ServerPlayer player, MeleeItem weapon, Hit hit, List<LivingEntity> targets) {
            if (hit.move != Move.DAGGER_BOTH || targets.isEmpty()) return;
            List<LivingEntity> counted = List.copyOf(targets);
            Lingering.start(player, "off_by_one_again", AGAIN_AFTER + 1, age -> {
                if (!holds(player, weapon)) return false;
                if (age < AGAIN_AFTER) return true;
                Vec3 ahead = KitTargeting.horizontalLook(player);
                for (LivingEntity target : counted) {
                    if (!target.isAlive()) continue;
                    weapon.strike(player, target, DamageEvent.Kind.MELEE, AGAIN, 0, 0, 1);
                    Vec3 at = target.getBoundingBox().getCenter();
                    UncommonFx.slash(player.serverLevel(), me.palette(), -1, at.subtract(ahead.scale(1.1)), ahead, 1.3, 140, Fx.Way.FROM_LEFT, false, 8);
                    UncommonFx.sprite(player.serverLevel(), me.palette(), Fx.art(me, "one"), target.position().add(0, target.getBbHeight() + 0.3, 0), 0.22, 0.45, 11);
                }
                KitFx.sound(player, SoundEvents.PLAYER_ATTACK_WEAK, 0.9f, 1.8f);
                return false;
            });
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            Vec3 eye = player.getEyePosition().add(0, -0.35, 0), want = eye.add(player.getLookAngle().scale(THROW));
            var wall = player.level().clip(new ClipContext(eye, want, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            Vec3 end = wall.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? want : wall.getLocation().subtract(player.getLookAngle().scale(0.3));
            MeleeItem.show(player, Move.PICK, 1, Vec3.ZERO, 0);
            UncommonFx.spin(player.serverLevel(), me.palette(), Fx.art(me, "knife"), eye.add(player.getLookAngle().scale(0.8)), end, KNIFE, OUT + 1);
            // Specks of light left along the way out.
            for (int i = 1; i <= 4; i++) UncommonFx.burst(player.serverLevel(), me.palette(), eye.lerp(end, i / 4.5), 4, 0.5, 6 + i * 3);
            KitFx.sound(player, SoundEvents.TRIDENT_THROW.value(), 0.7f, 1.7f);
            Lingering.start(player, "off_by_one_knife", OUT + BACK + ON * 2, flight(player, weapon, eye, end));
            return false;
        }

        /** Out, back, on past the thrower by so much, and into the hand. It cuts whoever it passes once on each of the first three. */
        private IntPredicate flight(ServerPlayer player, MeleeItem weapon, Vec3 from, Vec3 turn) {
            Vec3[] at = {from, Vec3.ZERO};
            Set<Integer> passed = new HashSet<>();
            return age -> {
                if (!holds(player, weapon)) return false;
                if (age == OUT || age == OUT + BACK) passed.clear();
                Vec3 next;
                if (age < OUT) {
                    next = from.lerp(turn, (age + 1.0) / OUT);
                } else if (age < OUT + BACK) {
                    next = turn.lerp(hand(player), (age - OUT + 1.0) / BACK);
                } else if (age < OUT + BACK + ON) {
                    if (age == OUT + BACK) {
                        Vec3 on = hand(player).subtract(turn);
                        Vec3 flat = new Vec3(on.x, 0, on.z);
                        at[1] = (flat.lengthSqr() < 1e-6 ? KitTargeting.horizontalLook(player).scale(-1) : flat.normalize()).scale(PAST);
                    }
                    next = hand(player).add(at[1].scale((age - OUT - BACK + 1.0) / ON));
                } else {
                    next = at[0].lerp(hand(player), (age - OUT - BACK - ON + 1.0) / ON);
                }
                // The way out was drawn at the press.
                if (age >= OUT) UncommonFx.spin(player.serverLevel(), me.palette(), Fx.art(me, "knife"), at[0], next, KNIFE, 2);
                if (age < OUT + BACK + ON && next.distanceToSqr(at[0]) > 1e-6) {
                    for (LivingEntity target : Kit.line(player, at[0], next, 1.6)) {
                        if (!passed.add(target.getId())) continue;
                        Kit.hurt(player, weapon, target, DAMAGE, 0.2, 0.05, 2);
                        UncommonFx.burst(player.serverLevel(), me.palette(), target.getBoundingBox().getCenter(), 8, 0.9, 8);
                        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_CRIT, 0.7f, 1.7f);
                    }
                }
                at[0] = next;
                return true;
            };
        }
    }
}
