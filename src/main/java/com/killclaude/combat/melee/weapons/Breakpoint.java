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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Uncommon spear: a winged spear. Its skill sets a breakpoint: a row of stakes across the way ahead that stops whoever runs into it, throws
 * them back and hurts them.
 */
@KitWeapon
public final class Breakpoint extends MeleeWeapon {
    public static final double REACH = 4.2, WIDTH = 1.0, STAB = 14, DEEP = 27;
    public static final int STAB_TICKS = 7, DEEP_TICKS = 10;
    public static final double CATCH = 24, AHEAD = 3.4, HALF = 3.5, THICK = 0.55;
    public static final int STANDS = 100, HALT = 30, AGAIN = 20, TIMES = 3, RECHARGE = 220;

    @Override
    public String id() {
        return "breakpoint";
    }

    @Override
    public Tier tier() {
        return Tier.UNCOMMON;
    }

    @Override
    public Family family() {
        return Family.SPEARS;
    }

    @Override
    public Chain chain() {
        return Chain.of(LooseHits.THRUST, 1.35,
                Hit.thrust(REACH, WIDTH, STAB, STAB_TICKS, Move.THRUST).push(0.2, 0.03),
                Hit.thrust(REACH, WIDTH, STAB, STAB_TICKS, Move.THRUST).push(0.2, 0.03),
                Hit.thrust(REACH + 0.4, WIDTH + 0.2, DEEP, DEEP_TICKS, Move.LONG_THRUST).push(0.8, 0.15).step(0.2).hitStop(3));
    }

    /** A thrust also shows beside the body, where one behind the player can see it. The usual one is drawn too. */
    @Override
    public boolean drawsSwing(ServerPlayer player, Hit hit) {
        var level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player), right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 tip = player.position().add(ahead.scale(hit.reach)).add(0, 0.9, 0);
        for (int side : new int[] {1}) {
            // Long and wide of the body, or from behind it hides it.
            Vec3 from = player.position().add(ahead.scale(0.6)).add(right.scale(side * 1.6)).add(0, 1.0, 0);
            UncommonFx.thrust(level, Palette.TEAL, from, tip.add(ahead.scale(0.4)).add(right.scale(side * 1.35)), 8);
        }
        UncommonFx.burst(level, Palette.TEAL, tip, 7, 0.9, 10);
        return false;
    }

    @Override
    public Special special() {
        return new Stakes(this);
    }

    @Override
    public Set<BuildTag> tags() {
        return BuildTag.of(BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "a long winged spear that can plant a row of stakes across the way ahead, which stops, throws back and hurts whoever runs into it";
    }

    @Override
    public Map<String, double[]> numbers() {
        return Map.of("desc", new double[] {2, STAB, DEEP}, "more", new double[] {STANDS / 20.0, CATCH, TIMES, RECHARGE / 20.0});
    }

    @Override
    public Map<String, PixelArt> art() {
        return Map.of("stake", STAKE, "dot", DOT, "pause", PAUSE);
    }

    private static final double TALL = 1.15;

    /** A spear in the middle with a stake leaning either way through it. */
    private static final PixelArt STAKE = new PixelArt(
            "......k......",
            ".....kck.....",
            "....kccbk....",
            "....kcbbk....",
            "....kcbek....",
            ".kk..kbk..kk.",
            ".kck.kek.kck.",
            ".kcbkkbkkbbk.",
            "..kbk.b.kbk..",
            "...kbkbkbk...",
            "....kbkbk....",
            ".....kbk.....",
            "....kbkbk....",
            "...kbk.kbk...",
            "..kbk.k.kbk..",
            ".kbk.kbk.kbk.",
            "kbk..kbk..kbk");

    /** The red dot in the margin. */
    private static final PixelArt DOT = new PixelArt(
            "..kkkkk..",
            ".kbbbbbk.",
            "kbwwbbbbk",
            "kbwbbbbbk",
            "kbbbbbbbk",
            "kbbbbbbek",
            "kbbbbbeek",
            ".kbeeeek.",
            "..kkkkk..");

    /** Execution paused: what stands over whoever it has stopped. */
    private static final PixelArt PAUSE = new PixelArt(
            "kkkk.kkkk",
            "kcck.kcck",
            "kcbk.kcbk",
            "kcbk.kcbk",
            "kcbk.kcbk",
            "kbek.kbek",
            "kkkk.kkkk");

    /** How often each has been caught, and when last, and from which side they came. */
    private static final class Caught {
        final double side;
        int times, at = -AGAIN;

        Caught(double side) {
            this.side = side;
        }
    }

    private static final class Stakes implements Special {
        private final MeleeWeapon me;

        Stakes(MeleeWeapon me) {
            this.me = me;
        }

        @Override
        public int recharge() {
            return RECHARGE;
        }

        @Override
        public boolean tick(ServerPlayer player, MeleeItem weapon, Use use, boolean held) {
            use.done = true;
            MeleeItem.show(player, Move.LONG_THRUST, 0.8, Vec3.ZERO, 0);
            Vec3 ahead = KitTargeting.horizontalLook(player), across = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 middle = barrierMiddle(player, ahead);
            List<Vec3> feet = feet(player, middle, across);
            for (Vec3 foot : feet) {
                UncommonFx.plane(player.serverLevel(), me.palette(), Fx.art(me, "stake"), foot, ahead, TALL, Fx.Motion.RISE, 11);
                UncommonFx.burst(player.serverLevel(), Palette.EARTH, foot.add(0, 0.15, 0), 7, 0.9, 10);
            }
            UncommonFx.crack(player.serverLevel(), me.palette(), middle.subtract(across.scale(HALF)), middle.add(across.scale(HALF)), 14);
            KitFx.sound(player, SoundEvents.TRIDENT_HIT_GROUND, 1.3f, 0.7f);
            KitFx.sound(player, SoundEvents.ANVIL_LAND, 0.35f, 1.7f);
            Map<LivingEntity, Caught> caught = new HashMap<>();
            Lingering.start(player, "breakpoint", STANDS, age -> {
                if (!player.getMainHandItem().is(weapon)) return false;
                stand(player, feet, middle, across, ahead, age);
                catchThem(player, weapon, caught, middle, ahead, across, age);
                if (age == STANDS - 1) for (Vec3 foot : feet) UncommonFx.burst(player.serverLevel(), me.palette(), foot.add(0, 0.7, 0), 8, 1.0, 10);
                return true;
            });
            return false;
        }

        /** So far ahead along the floor, or just short of a wall. */
        private Vec3 barrierMiddle(ServerPlayer player, Vec3 ahead) {
            Vec3 from = player.position().add(0, 0.8, 0);
            var hit = player.level().clip(new ClipContext(from, from.add(ahead.scale(AHEAD)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            return Kit.ground(player, hit.getType() == HitResult.Type.MISS ? hit.getLocation() : hit.getLocation().subtract(ahead.scale(0.4)));
        }

        /** A stake every metre and a bit, as far to each side as there is room. */
        private List<Vec3> feet(ServerPlayer player, Vec3 middle, Vec3 across) {
            List<Vec3> feet = new ArrayList<>();
            for (int side = -1; side <= 1; side += 2) {
                for (double d = side < 0 ? 0.6 : -0.6; Math.abs(d) <= HALF; d += side * 1.2) {
                    if (d * side < 0) continue;
                    Vec3 at = middle.add(across.scale(d)).add(0, 0.8, 0);
                    if (player.level().clip(new ClipContext(middle.add(0, 0.8, 0), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) break;
                    feet.add(Kit.ground(player, at.add(0, -0.8, 0)));
                }
            }
            return feet;
        }

        private void stand(ServerPlayer player, List<Vec3> feet, Vec3 middle, Vec3 across, Vec3 ahead, int age) {
            if (age >= 8 && age % 4 == 0 && age < STANDS - 2) {
                for (Vec3 foot : feet) UncommonFx.plane(player.serverLevel(), me.palette(), Fx.art(me, "stake"), foot, ahead, TALL, Fx.Motion.STAND, Math.min(7, STANDS - age));
            }
            if (age % 4 == 0 && age < STANDS - 2) {
                int ticks = Math.min(7, STANDS - age);
                // The line between the stakes, and a red dot at either end of it, well to the sides.
                UncommonFx.beam(player.serverLevel(), me.palette(), middle.subtract(across.scale(HALF)).add(0, 0.45, 0), middle.add(across.scale(HALF)).add(0, 0.45, 0), 0.05, ticks);
                for (int side = -1; side <= 1; side += 2) {
                    UncommonFx.hover(player.serverLevel(), Palette.BLOOD, Fx.art(me, "dot"), middle.add(across.scale(side * (HALF + 0.35))).add(0, 1.85, 0), 0.28, ticks, -1);
                }
            }
        }

        /** Whoever touches it, or has got across it, is put back on the side they came from. */
        private void catchThem(ServerPlayer player, MeleeItem weapon, Map<LivingEntity, Caught> caught, Vec3 middle, Vec3 ahead, Vec3 across, int age) {
            for (LivingEntity target : Kit.around(player, middle, HALF + 2)) {
                Vec3 to = target.position().subtract(middle);
                double deep = to.dot(ahead), along = to.dot(across);
                if (Math.abs(along) > HALF + target.getBbWidth() / 2) continue;
                Caught one = caught.get(target);
                double reach = THICK + target.getBbWidth() / 2;
                if (one == null) {
                    if (Math.abs(deep) > reach + 1.5) continue;
                    // Whoever stands right in it counts as coming from beyond.
                    one = new Caught(Math.abs(deep) < 0.2 ? 1 : Math.signum(deep));
                    caught.put(target, one);
                }
                boolean through = Math.signum(deep) != one.side && Math.abs(deep) < 1.6;
                if (Math.abs(deep) >= reach && !through) continue;
                if (!Kit.isBoss(target)) {
                    target.setDeltaMovement(ahead.scale(one.side * (through ? 0.55 : 0.34)).add(0, Math.min(target.getDeltaMovement().y, 0.1), 0));
                    target.hurtMarked = true;
                }
                if (one.times >= TIMES || age - one.at < AGAIN) continue;
                one.times++;
                one.at = age;
                Kit.hurt(player, weapon, target, CATCH, 0, 0, 3);
                Kit.stun(player, target, HALT);
                Vec3 at = target.getBoundingBox().getCenter();
                UncommonFx.burst(player.serverLevel(), Palette.BLOOD, at, 12, 1.1, 10);
                UncommonFx.spikes(player.serverLevel(), me.palette(), target.position(), target.position(), 1.1, 1, 14);
                UncommonFx.hover(player.serverLevel(), me.palette(), Fx.art(me, "pause"), target.position().add(0, target.getBbHeight() + 0.45, 0), 0.19, HALT - 6, -1);
                KitFx.sound(player.serverLevel(), at, SoundEvents.TRIDENT_HIT, 1f, 0.8f);
            }
        }
    }
}
